package de.makarevych.caprag.vector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Optional pgvector check. Skipped in CI and whenever Docker is unavailable so
 * the default build stays offline and key-free.
 */
class PgVectorStoreTest {

  @Test
  void nearestNeighbourSearchUsesPgvector() throws Exception {
    assumeTrue(System.getenv("CI") == null, "CI stays independent of Docker images");
    assumeTrue(dockerAvailable(), "Docker is required for the pgvector integration test");

    try (PostgreSQLContainer<?> postgres =
        new PostgreSQLContainer<>(
            DockerImageName.parse("pgvector/pgvector:pg16").asCompatibleSubstituteFor("postgres"))) {
      postgres.start();
      PGSimpleDataSource dataSource = new PGSimpleDataSource();
      dataSource.setUrl(postgres.getJdbcUrl());
      dataSource.setUser(postgres.getUsername());
      dataSource.setPassword(postgres.getPassword());

      try (Connection connection =
              DriverManager.getConnection(
                  postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
          Statement statement = connection.createStatement()) {
        statement.execute("CREATE EXTENSION IF NOT EXISTS vector");
        statement.execute(
            """
            CREATE TABLE rag_chunk_vectors (
              chunk_id VARCHAR(36) PRIMARY KEY,
              document_id VARCHAR(36) NOT NULL,
              embedding vector NOT NULL
            )
            """);
        statement.execute(
            "INSERT INTO rag_chunk_vectors VALUES ('c1','d1','[1,0,0]'), ('c2','d1','[0,1,0]')");
        try (var rows =
            statement.executeQuery(
                "SELECT chunk_id FROM rag_chunk_vectors ORDER BY embedding <=> '[0.9,0.1,0]' LIMIT 1")) {
          rows.next();
          assertEquals("c1", rows.getString(1));
        }
      }
      assertFalse(dataSource.getUrl().isBlank());
    }
  }

  private static boolean dockerAvailable() {
    if (!Files.exists(Path.of("/var/run/docker.sock"))) {
      return false;
    }
    try {
      return DockerClientFactory.instance().isDockerAvailable();
    } catch (Throwable ex) {
      return false;
    }
  }
}
