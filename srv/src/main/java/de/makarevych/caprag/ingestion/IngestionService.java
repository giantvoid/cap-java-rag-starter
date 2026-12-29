package de.makarevych.caprag.ingestion;

import cds.gen.sap.cap.rag.DocumentChunks;
import cds.gen.sap.cap.rag.DocumentChunks_;
import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.sap.cds.ql.Delete;
import com.sap.cds.ql.Insert;
import com.sap.cds.ql.Select;
import com.sap.cds.ql.Update;
import com.sap.cds.services.persistence.PersistenceService;
import de.makarevych.caprag.provider.EmbeddingProvider;
import de.makarevych.caprag.vector.EmbeddingCodec;
import de.makarevych.caprag.vector.VectorStore;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Extracts text, stores a content hash, writes chunks, and stores embeddings.
 * {@code INDEXED} means the document is chunked and searchable.
 */
@Service
public class IngestionService {

  private final PersistenceService db;
  private final DocumentParser parser;
  private final TextChunker chunker;
  private final ChunkingProperties properties;
  private final EmbeddingProvider embeddings;
  private final VectorStore vectors;

  public IngestionService(
      PersistenceService db,
      DocumentParser parser,
      TextChunker chunker,
      ChunkingProperties properties,
      EmbeddingProvider embeddings,
      VectorStore vectors) {
    this.db = db;
    this.parser = parser;
    this.chunker = chunker;
    this.properties = properties;
    this.embeddings = embeddings;
    this.vectors = vectors;
  }

  public Documents ingest(String documentId) {
    Documents document = load(documentId);
    Source source = readSource(document);
    if (source == null) {
      return document;
    }
    byte[] bytes = source.bytes();

    String hash = ContentHasher.sha256Hex(bytes);
    if (hash.equals(document.getContentHash())
        && IndexingStatus.INDEXED.equals(document.getStatus())
        && document.getChunkCount() != null
        && document.getChunkCount() > 0
        && chunksHaveEmbeddings(documentId)) {
      return document;
    }

    mark(documentId, IndexingStatus.PROCESSING, null, document.getChunkCount(), hash, null);
    try {
      if (bytes.length > properties.getMaxUploadBytes()) {
        throw new IngestionException(
            "Document exceeds the maximum upload size of " + properties.getMaxUploadBytes() + " bytes");
      }
      List<ExtractedSection> sections =
          parser.parse(document.getFileName(), document.getMimeType(), bytes);
      List<ChunkDraft> drafts = chunker.chunk(sections, properties);
      if (drafts.isEmpty()) {
        throw new IngestionException("No extractable text found in the document");
      }
      vectors.deleteByDocument(documentId);
      replaceChunks(documentId, drafts);
      embedChunks(documentId);
      // Keep the original Markdown/text in rawContent so a later hash still
      // describes the uploaded source. PDF uploads store extracted text there.
      String extracted = source.fromMedia() ? joinSections(sections) : null;
      mark(documentId, IndexingStatus.INDEXED, null, drafts.size(), hash, extracted);
    } catch (RuntimeException ex) {
      String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
      mark(documentId, IndexingStatus.FAILED, truncate(message, 1000), 0, hash, null);
      vectors.deleteByDocument(documentId);
      db.run(Delete.from(DocumentChunks_.class).where(c -> c.document_ID().eq(documentId)));
    }
    return load(documentId);
  }

  private Documents load(String documentId) {
    return db.run(
            Select.from(Documents_.class)
                .columns(
                    d -> d.ID(),
                    d -> d.title(),
                    d -> d.fileName(),
                    d -> d.mimeType(),
                    d -> d.contentHash(),
                    d -> d.status(),
                    d -> d.errorMessage(),
                    d -> d.chunkCount(),
                    d -> d.rawContent(),
                    d -> d.content())
                .byId(documentId))
        .single(Documents.class);
  }

  private Source readSource(Documents document) {
    InputStream stream = document.getContent();
    if (stream != null) {
      try (stream) {
        byte[] bytes = stream.readAllBytes();
        if (bytes.length > 0) {
          return new Source(bytes, true);
        }
      } catch (IOException e) {
        throw new IngestionException("Could not read uploaded content", e);
      }
    }
    String raw = document.getRawContent();
    if (raw != null && !raw.isBlank()) {
      return new Source(raw.getBytes(StandardCharsets.UTF_8), false);
    }
    return null;
  }

  private record Source(byte[] bytes, boolean fromMedia) {}

  private void replaceChunks(String documentId, List<ChunkDraft> drafts) {
    db.run(Delete.from(DocumentChunks_.class).where(c -> c.document_ID().eq(documentId)));
    List<DocumentChunks> rows = new ArrayList<>();
    for (ChunkDraft draft : drafts) {
      DocumentChunks chunk = DocumentChunks.create();
      chunk.setId(UUID.randomUUID().toString());
      chunk.setDocumentId(documentId);
      chunk.setChunkIndex(draft.chunkIndex());
      chunk.setSectionTitle(draft.sectionTitle());
      chunk.setPageNumber(draft.pageNumber());
      chunk.setContent(draft.content());
      chunk.setTokenCount(draft.tokenCount());
      rows.add(chunk);
    }
    db.run(Insert.into(DocumentChunks_.class).entries(rows));
  }

  private void embedChunks(String documentId) {
    List<DocumentChunks> chunks =
        db.run(Select.from(DocumentChunks_.class).where(c -> c.document_ID().eq(documentId)))
            .listOf(DocumentChunks.class);
    for (DocumentChunks chunk : chunks) {
      float[] vector = embeddings.embed(embeddingText(chunk));
      DocumentChunks patch = DocumentChunks.create();
      patch.setEmbeddingModel(embeddings.model());
      patch.setEmbeddingJson(EmbeddingCodec.toJson(vector));
      db.run(Update.entity(DocumentChunks_.class).data(patch).byId(chunk.getId()));
      vectors.upsert(chunk.getId(), documentId, vector);
    }
  }

  private static String embeddingText(DocumentChunks chunk) {
    String title = chunk.getSectionTitle() == null ? "" : chunk.getSectionTitle() + " ";
    return title + chunk.getContent();
  }

  private boolean chunksHaveEmbeddings(String documentId) {
    List<DocumentChunks> chunks =
        db.run(Select.from(DocumentChunks_.class).where(c -> c.document_ID().eq(documentId)))
            .listOf(DocumentChunks.class);
    if (chunks.isEmpty()) {
      return false;
    }
    return chunks.stream()
        .allMatch(chunk -> chunk.getEmbeddingJson() != null && !chunk.getEmbeddingJson().isBlank());
  }

  private void mark(
      String documentId,
      String status,
      String errorMessage,
      Integer chunkCount,
      String hash,
      String rawContent) {
    Documents patch = Documents.create();
    patch.setStatus(status);
    patch.setErrorMessage(errorMessage);
    patch.setChunkCount(chunkCount);
    patch.setContentHash(hash);
    if (rawContent != null) {
      patch.setRawContent(rawContent);
    }
    db.run(Update.entity(Documents_.class).data(patch).byId(documentId));
  }

  private static String joinSections(List<ExtractedSection> sections) {
    StringBuilder text = new StringBuilder();
    for (ExtractedSection section : sections) {
      if (!text.isEmpty()) {
        text.append("\n\n");
      }
      text.append(section.text());
    }
    return text.toString();
  }

  private static String truncate(String value, int max) {
    return value.length() <= max ? value : value.substring(0, max);
  }
}
