package de.makarevych.caprag.seed;

import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.sap.cds.ql.Insert;
import com.sap.cds.ql.Select;
import com.sap.cds.services.persistence.PersistenceService;
import de.makarevych.caprag.PostgresSchemaInitializer;
import de.makarevych.caprag.ingestion.IngestionService;
import org.springframework.beans.factory.ObjectProvider;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Loads the synthetic sample documents on first start when seeding is enabled
 * and the document table is still empty.
 */
@Component
public class SampleDataSeeder implements ApplicationRunner {

  private static final Logger LOG = LoggerFactory.getLogger(SampleDataSeeder.class);

  private static final List<SampleDocument> SAMPLES =
      List.of(
          new SampleDocument("Synthetic Travel Policy", "HR", "travel-policy.md"),
          new SampleDocument("Synthetic IT Security Policy", "IT", "it-security-policy.md"),
          new SampleDocument("Synthetic Product Handbook", "Product", "product-handbook.md"),
          new SampleDocument("Synthetic Procurement Policy", "Finance", "procurement-policy.md"));

  private final PersistenceService db;
  private final IngestionService ingestion;
  private final boolean enabled;

  public SampleDataSeeder(
      PersistenceService db,
      IngestionService ingestion,
      ObjectProvider<PostgresSchemaInitializer> schema,
      @Value("${rag.seed.enabled:false}") boolean enabled) {
    this.db = db;
    this.ingestion = ingestion;
    this.enabled = enabled;
    schema.ifAvailable(initializer -> {});
  }

  @Override
  public void run(ApplicationArguments args) {
    if (!enabled) {
      return;
    }
    long existing = db.run(Select.from(Documents_.class)).rowCount();
    if (existing > 0) {
      LOG.info("Sample data seed skipped because {} document(s) already exist", existing);
      return;
    }
    for (SampleDocument sample : SAMPLES) {
      String id = UUID.randomUUID().toString();
      byte[] bytes = read(sample.fileName());
      Documents document = Documents.create();
      document.setId(id);
      document.setTitle(sample.title());
      document.setCategory(sample.category());
      document.setFileName(sample.fileName());
      document.setMimeType("text/markdown");
      document.setStatus(IndexingStatus.NEW);
      document.setChunkCount(0);
      document.setRawContent(new String(bytes, StandardCharsets.UTF_8));
      document.setContent(new ByteArrayInputStream(bytes));
      db.run(Insert.into(Documents_.class).entry(document));
      Documents indexed = ingestion.ingest(id);
      LOG.info(
          "Seeded {} as {} with {} chunk(s)",
          sample.fileName(),
          indexed.getStatus(),
          indexed.getChunkCount());
    }
  }

  private static byte[] read(String fileName) {
    ClassPathResource resource = new ClassPathResource("sample-data/" + fileName);
    try (InputStream in = resource.getInputStream()) {
      return in.readAllBytes();
    } catch (IOException e) {
      throw new IllegalStateException("Missing sample document " + fileName, e);
    }
  }

  private record SampleDocument(String title, String category, String fileName) {}
}
