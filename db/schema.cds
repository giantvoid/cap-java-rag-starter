namespace sap.cap.rag;

using { cuid, managed } from '@sap/cds/common';

type IndexingStatus : String(20) enum {
  NEW;
  PROCESSING;
  INDEXED;
  FAILED;
}

/**
 * Uploaded source document and its indexing state.
 * `content` holds the original file. `rawContent` holds the uploaded Markdown
 * or text, or the text extracted from a PDF.
 */
entity Documents : cuid, managed {
  title         : String(255) not null;
  category      : String(100);
  fileName      : String(255) not null;
  mimeType      : String(100) not null;
  contentHash   : String(64);
  status        : IndexingStatus default 'NEW';
  errorMessage  : String(1000);
  chunkCount    : Integer default 0;
  rawContent    : LargeString;
  content       : LargeBinary @Core.MediaType: mimeType @Core.ContentDisposition.Filename: fileName;
  chunks        : Composition of many DocumentChunks on chunks.document = $self;
}

/**
 * Retrieval chunk derived from a document.
 * `embeddingJson` is the H2 / in-memory fallback; pgvector stores a native vector beside this row.
 */
entity DocumentChunks : cuid {
  document       : Association to Documents not null;
  chunkIndex     : Integer not null;
  sectionTitle   : String(255);
  pageNumber     : Integer;
  content        : LargeString not null;
  tokenCount     : Integer;
  embeddingModel : String(100);
  embeddingJson  : LargeString;
}

/**
 * Persistent audit trail of chat questions.
 * Local runs record only synthetic mock users (`admin`, `reader`).
 * Productive deployments must define retention and deletion periods.
 */
entity QueryAuditLogs : cuid {
  askedAt          : Timestamp not null;
  askedBy          : String(100) not null;
  question         : String(2000) not null;
  answerPreview    : String(1000);
  citedDocumentIds : String(1000);
  providerName     : String(100);
  modelName        : String(100);
  latencyMs        : Integer;
  status           : String(30); // OK, NO_CONTEXT, ERROR
}
