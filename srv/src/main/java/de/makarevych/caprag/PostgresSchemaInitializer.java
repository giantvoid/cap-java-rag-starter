package de.makarevych.caprag;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

/**
 * Applies the generated PostgreSQL schema once. The CAP deploy script starts
 * with DROP statements, so it must not run again after the first start.
 */
@Component
@Profile("local-pgvector")
public class PostgresSchemaInitializer {

  public PostgresSchemaInitializer(DataSource dataSource) {
    try (Connection connection = dataSource.getConnection()) {
      if (documentsTableExists(connection)) {
        return;
      }
      ScriptUtils.executeSqlScript(
          connection, new ClassPathResource("schema-postgres.sql"));
    } catch (SQLException e) {
      throw new IllegalStateException("Could not initialize the PostgreSQL schema", e);
    }
  }

  private static boolean documentsTableExists(Connection connection) throws SQLException {
    try (ResultSet tables =
        connection.getMetaData().getTables(null, null, "sap_cap_rag_documents", null)) {
      if (tables.next()) {
        return true;
      }
    }
    try (ResultSet tables =
        connection.getMetaData().getTables(null, null, "sap_cap_rag_Documents", null)) {
      return tables.next();
    }
  }
}
