package de.makarevych.caprag;

import de.makarevych.caprag.ingestion.ChunkingProperties;
import de.makarevych.caprag.ingestion.DocumentParser;
import de.makarevych.caprag.ingestion.TextChunker;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ChunkingProperties.class)
public class IngestionConfiguration {

  @Bean
  DocumentParser documentParser() {
    return new DocumentParser();
  }

  @Bean
  TextChunker textChunker() {
    return new TextChunker();
  }
}
