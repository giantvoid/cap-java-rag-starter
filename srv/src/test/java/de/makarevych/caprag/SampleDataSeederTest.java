package de.makarevych.caprag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cds.gen.sap.cap.rag.Documents;
import cds.gen.sap.cap.rag.Documents_;
import cds.gen.sap.cap.rag.IndexingStatus;
import com.sap.cds.ql.Select;
import com.sap.cds.services.persistence.PersistenceService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "rag.seed.enabled=true")
class SampleDataSeederTest {

  @Autowired private PersistenceService db;

  @Test
  void seedsAndIndexesSyntheticDocuments() {
    List<Documents> documents = db.run(Select.from(Documents_.class)).listOf(Documents.class);
    assertEquals(4, documents.size());
    assertTrue(documents.stream().allMatch(document -> IndexingStatus.INDEXED.equals(document.getStatus())));
    assertTrue(documents.stream().allMatch(document -> document.getChunkCount() != null && document.getChunkCount() > 0));
    assertTrue(
        documents.stream().anyMatch(document -> "Synthetic Travel Policy".equals(document.getTitle())));
  }
}
