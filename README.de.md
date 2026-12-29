# CAP Java RAG Starter

Referenzanwendung für einen **Enterprise Knowledge Assistant**: Mitarbeitende
stellen Fragen an interne Richtlinien und Produkthandbücher. Die Anwendung
antwortet nur auf Basis dieser Dokumente und nennt die Quellen.

Öffentliches Portfolio-Projekt von
[Andriy Makarevych](https://andriy-makarevych.de), Senior Freelance Developer
in Köln (Enterprise Java, SAP BTP / CAP / UI5, KI und RAG).

Englische Hauptdokumentation: [README.md](README.md).

## Ziel

Ein kompaktes SAP-CAP-Java-Starterkit, das Enterprise Java, CAP/UI5 und
nachvollziehbares RAG in einem lokal lauffähigen Projekt zeigt. Der
Demo-Mandant ist das fiktive Unternehmen Northwind Industrial Components.
Alle Beispieldokumente sind synthetisch.

Der Standardstart nutzt Mock-Provider ohne API-Schlüssel. Der Mock ist nur
für Tests und die Demo gedacht. Sein Embedding ist ein lexikalischer Hash
über Tokens. Deutsche Fragen an die englischen Beispieldokumente finden
damit den richtigen Abschnitt nicht. Für sprachübergreifende Suche braucht
es ein echtes mehrsprachiges Embedding-Modell.

## Screenshots

Aufgenommen nach dem lokalen Compose-Start mit Mock-Providern und den
geladenen synthetischen Dokumenten.

### Fiori-Elements-Dokumentenliste

![Fiori-Elements List Report mit indexierten synthetischen Dokumenten](docs/screenshots/admin-list-report.png)

### Object Page

![Object Page der synthetischen Reiserichtlinie](docs/screenshots/admin-object-page.png)

### Chat mit Quellen

![UI5-Chat mit Antwort und Quellen](docs/screenshots/chat-answer-with-sources.png)

Der Chat-Screenshot nutzt die Standard-Mock-Provider. Die Antwort zitiert
einen gefundenen Ausschnitt und listet die Quellen. Ein lokales oder
gehostetes Modell formuliert aus denselben Quellen ausführlicher.

### Demo

![Compose-Demo mit Dokumentenliste, Object Page, Audit-Log und Chat mit Quellen](docs/screenshots/demo.gif)

## Architektur

```
Browser (Fiori Elements Admin + UI5-Chat, Assets lokal)
        |
        | OData V4
        v
CAP Java / Spring Boot
  KnowledgeAdminService  (KnowledgeAdmin)
  KnowledgeChatService   (KnowledgeReader, Aktion ask)
        |
        v
RAG-Kern: parsen, chunken, embedden, suchen, zitieren, auditieren
        |
        +-- LLM / Embeddings
        |     Mock | lokales Ollama | OpenAI-kompatibel | Ollama Cloud (Chat)
        +-- Vektorspeicher
              H2 im Prozess | PostgreSQL + pgvector
```

Details: [docs/architecture.md](docs/architecture.md).

## Stand

**Die Meilensteine M1 bis M5 sind umgesetzt. M6 ist optional und noch nicht begonnen.**

| Meilenstein | Inhalt | Stand |
| --- | --- | --- |
| M1 Fundament und Datenmodell | CAP Java, CDS-Schema, Mock-Rollen, H2, CI | Enthalten |
| M2 Ingestion und Chunking | Upload, Textextraktion, Chunking | Enthalten |
| M3 Vektorsuche und RAG-Kern | Provider, `ask()`, Quellen, Audit | Enthalten |
| M4 Fiori Elements und UI5-Chat | UI5 lokal, kein CDN | Enthalten |
| M5 Betrieb und Präsentation | Docker Compose, Beispieldokumente, Screenshots | In dieser Revision enthalten |
| M6 Optionale BTP-Adapter | HANA Cloud Vector Engine, SAP AI Core | Noch nicht begonnen |

## Schnellstart mit Docker Compose

Voraussetzungen: Docker Engine und Docker Compose.

```bash
docker compose up --build
```

Danach im Browser:

- Startseite: <http://localhost:8080/>
- Fiori-Elements-Admin: <http://localhost:8080/admin/index.html>
- Audit-Log: <http://localhost:8080/admin/index.html#/QueryAuditLogs>
- UI5-Chat: <http://localhost:8080/chat/index.html>

Beim ersten Start legt die Anwendung das PostgreSQL-Schema an und lädt vier
synthetische Dokumente. Spätere Starts behalten das Volume und laden nicht
erneut.

Mock-Benutzer ohne Passwort: `admin` (Admin und Lesen) und `reader` (Lesen
und Chat). Das Compose-Datenbankpasswort `caprag` gilt nur für den lokalen
Demo-Start.

### Optionales lokales Ollama

```bash
docker compose --profile ollama up --build
./scripts/ollama-pull.sh
SPRING_PROFILES_ACTIVE=local-pgvector,ollama \
RAG_LLM_PROVIDER=ollama RAG_EMBEDDING_PROVIDER=ollama \
  docker compose --profile ollama up --build
```

Die Anwendung erreicht den Ollama-Container unter `http://ollama:11434`.
Das Pull-Skript lädt `llama3.2` für den Chat und `bge-m3` für Embeddings.
`bge-m3` ist das mehrsprachige Modell in der Ollama-Bibliothek
(`ollama pull bge-m3`). Nach einem Wechsel des Embedding-Modells die
Dokumente neu indexieren.

### Empfohlener echter Start: Ollama Cloud Chat und lokale mehrsprachige Embeddings

Ollama Cloud liefert nur Chat. Stand 29.12.2026 hat der Cloud-Katalog keine
Embedding-Modelle. Für die Suche, auch bei deutschen Fragen an die
englischen Beispieldokumente, lokales Ollama mit `bge-m3` verwenden. Der
Schlüssel gehört in die Umgebung, nicht ins Repository:

```bash
docker compose --profile ollama up --build
docker compose --profile ollama exec ollama ollama pull bge-m3
export OLLAMA_API_KEY=...
SPRING_PROFILES_ACTIVE=local-pgvector,ollama-cloud \
RAG_LLM_PROVIDER=ollama-cloud \
RAG_EMBEDDING_PROVIDER=ollama \
OLLAMA_EMBEDDING_MODEL=bge-m3 \
  docker compose --profile ollama up --build
```

Ohne Docker lokales Ollama starten, `bge-m3` laden und dann:

```bash
export OLLAMA_API_KEY=...
RAG_LLM_PROVIDER=ollama-cloud \
RAG_EMBEDDING_PROVIDER=ollama \
OLLAMA_EMBEDDING_MODEL=bge-m3 \
  ./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2,ollama-cloud
```

Nach dem ersten Wechsel vom Mock neu indexieren. CI bleibt bei den
Mock-Providern und braucht weder Ollama noch einen Schlüssel.

### Ollama Cloud Chat mit Mock-Embeddings

Diese Kombination kann englische Demo-Fragen beantworten. Sie ist kein
sprachübergreifender Aufbau:

```bash
export OLLAMA_API_KEY=...
SPRING_PROFILES_ACTIVE=local-pgvector,ollama-cloud \
RAG_LLM_PROVIDER=ollama-cloud \
RAG_EMBEDDING_PROVIDER=mock \
  docker compose up --build
```

## Start ohne Docker

Voraussetzungen: Java 21, Node.js 22. Maven kommt über den Wrapper.

```bash
./mvnw -B verify
./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Das H2-Profil lädt dieselben Beispieldokumente beim ersten Start. CI bleibt
bei H2 und Mock-Providern und braucht weder Docker noch Modell noch Schlüssel.

## Konfiguration

Platzhalter stehen in [`.env.example`](.env.example). Die Datei enthält keine
Secrets.

| Variable | Standard | Bedeutung |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `local-pgvector` in Compose | Spring-Profile |
| `RAG_SEED_SAMPLE_DATA` | `true` für `local-h2` und `local-pgvector` | Beispieldokumente laden, wenn die Tabelle leer ist |
| `RAG_LLM_PROVIDER` | `mock` | `mock`, `ollama`, `openai-compatible` oder `ollama-cloud` |
| `RAG_EMBEDDING_PROVIDER` | `mock` | `mock`, `ollama` oder `openai-compatible` |
| `RAG_CHUNK_TARGET_TOKENS` | `600` | Fenstergröße in Wörtern |
| `RAG_CHUNK_OVERLAP_TOKENS` | `80` | Überlappung in Wörtern |
| `RAG_MAX_UPLOAD_BYTES` | `10485760` | Maximale Upload-Größe |
| `RAG_RETRIEVAL_MIN_SCORE` | `0.25` | Minimaler Cosinus-Score für Kontext |
| `RAG_VECTOR_STORE` | `h2` / `pgvector` je Profil | Vektorspeicher |
| `POSTGRES_URL` | `jdbc:postgresql://localhost:5432/caprag` | JDBC-URL für `local-pgvector` |
| `POSTGRES_USER` | `caprag` | Datenbankbenutzer |
| `POSTGRES_PASSWORD` | leer außerhalb von Compose | Datenbankpasswort |
| `OLLAMA_BASE_URL` | `http://localhost:11434` (`http://ollama:11434` in Compose) | Lokales Ollama |
| `OLLAMA_API_KEY` | leer | Nur für Ollama Cloud Chat |
| `OPENAI_COMPATIBLE_BASE_URL` | leer | OpenAI-kompatibler Endpunkt |

## Provider-Matrix

| Profil | Chat | Embeddings | Secret | Hinweis |
| --- | --- | --- | --- | --- |
| `mock` | deterministischer Stub | deterministisches Hash-Embedding | keins | Nur Tests und Demo ohne Schlüssel; nicht mehrsprachig |
| `ollama` | lokales Ollama | lokales Ollama, empfohlen `bge-m3` | keins | Optionales Compose-Profil |
| `openai-compatible` | konfigurierbarer HTTP-Endpunkt | derselbe oder ein zweiter Endpunkt | optional | LM Studio, vLLM, gehostete APIs |
| `ollama-cloud` | `https://ollama.com` | lokales Ollama `bge-m3`, OpenAI-kompatibel oder Mock | `OLLAMA_API_KEY` | Nur Chat; für deutsche Fragen mit `bge-m3` kombinieren |

## Lizenz

Der eigene Quellcode in diesem Repository steht unter **Apache-2.0**. Siehe
[LICENSE](LICENSE) und [NOTICE](NOTICE).

SAP CAP und Fiori Elements sind **nicht** Apache-2.0. Es gelten die
SAP-Lizenzen:

- CAP Java und CDS-Werkzeuge: SAP Developer License 3.2 CAP
- `@sap/open.fe`: SAP Freeware License
- `sap.fe.base` und `sap.fe.controls`: SAP Developer License 3.2

Diese SAP-Pakete werden zur Build-Zeit geladen. Gebaute UI-Dateien werden
nicht committed. OpenUI5 selbst ist Apache-2.0. Details:
[THIRD_PARTY.md](THIRD_PARTY.md).

Der produktive Einsatz einer CAP-Anwendung ist an SAP BTP oder eine andere
von SAP lizenzierte Plattform gebunden.

## Roadmap

M6 bleibt optional und später: `mta.yaml` für SAP BTP sowie Adapter für
SAP HANA Cloud Vector Engine und SAP AI Core. Das ist nicht Teil dieser
Revision.
