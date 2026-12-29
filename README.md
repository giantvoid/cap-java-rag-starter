# CAP Java RAG Starter

Employees ask questions against internal policies and manuals. The service answers only from those documents, cites the sources, and keeps the data in the application.

[![CI](https://github.com/giantvoid/cap-java-rag-starter/actions/workflows/ci.yml/badge.svg)](https://github.com/giantvoid/cap-java-rag-starter/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache--2.0-blue.svg)](LICENSE)

## What this demonstrates

- Employees can ask about internal policies and manuals and get an answer that names the source passage.
- If the documents do not support the question, the service declines and cites nothing.
- Documents, answers, and the query log stay in the application. The first run needs no cloud account.
- The stack is SAP CAP Java with Fiori elements administration and a UI5 chat view.
- Chat and search models can be swapped: mock, local Ollama, Ollama Cloud, or an OpenAI-compatible endpoint.

Available for freelance projects from April 2027: [andriy-makarevych.de/en](https://andriy-makarevych.de/en/).

Public portfolio project by [Andriy Makarevych](https://andriy-makarevych.de), senior freelance developer in Cologne (Enterprise Java, SAP BTP / CAP / UI5, AI and RAG).

German overview: [README.de.md](README.de.md).

## The problem

Employees lose time searching internal policies and product manuals. A useful answer has to point back to the source passage. The documents should stay in the company's own system. This starter shows that flow on an SAP BTP / CAP Java stack: upload, index, ask, cite, and audit.

It is for:

- companies already running SAP BTP and CAP who need a document-grounded assistant
- teams that want a RAG starting point they can run locally
- developers evaluating CAP Java, Fiori elements, UI5, and pluggable model providers

The demo tenant is the fictional company Northwind Industrial Components. All sample documents are synthetic. The first start needs no API key. The mock providers are for tests and that no-key demo only.

## Demo

Recorded from a local start with mock providers and the seeded sample documents. The GIF is under 3 MB.

![Demo of the document list, object page, chat answer with sources, and audit log](docs/screenshots/demo.gif)

### Chat with sources

![UI5 chat answer with the cited travel-policy source](docs/screenshots/chat-answer-with-sources.png)

The mock model quotes the matching excerpt and returns only the source it used. A local or hosted model writes fuller prose from the same citations. If the documents do not support the question, the service returns no answer and no citations.

### Document list

![Fiori elements List Report with indexed synthetic documents](docs/screenshots/admin-list-report.png)

### Document Object Page

![Object Page for the synthetic travel policy, including chunks](docs/screenshots/admin-object-page.png)

## Architecture

```mermaid
flowchart TB
  UI["UI5 / Fiori<br/>chat and admin"]
  CAP["CAP Java services"]
  ING["Ingestion and chunking"]
  EMB["EmbeddingProvider"]
  VS["VectorStore<br/>H2 | pgvector"]
  LLM["LlmProvider<br/>Ollama Cloud | local Ollama<br/>OpenAI-compatible | mock"]
  AUD["Audit log"]

  UI --> CAP
  CAP --> ING
  ING --> EMB
  EMB --> VS
  VS --> LLM
  CAP --> AUD
```

`ask()` uses the same embedding provider and vector store, then calls the LLM. Every question writes an audit row.

Static copies for reuse: [docs/architecture.png](docs/architecture.png), [docs/architecture.svg](docs/architecture.svg). Source: [docs/architecture.mmd](docs/architecture.mmd). Longer notes: [docs/architecture.md](docs/architecture.md).

## Quick start with Docker Compose

Requirements: Docker Engine and Docker Compose.

```bash
docker compose up --build
```

Then open:

- Landing page: [http://localhost:8080/](http://localhost:8080/)
- Fiori elements admin: [http://localhost:8080/admin/index.html](http://localhost:8080/admin/index.html)
- Audit log: [http://localhost:8080/admin/index.html#/QueryAuditLogs](http://localhost:8080/admin/index.html#/QueryAuditLogs)
- UI5 chat: [http://localhost:8080/chat/index.html](http://localhost:8080/chat/index.html)

On first start the app creates the PostgreSQL schema and loads four synthetic documents. Later starts keep the database volume and do not seed again.

Local mock users (no password):

| User | Roles |
| --- | --- |
| `admin` | `KnowledgeAdmin`, `KnowledgeReader` |
| `reader` | `KnowledgeReader` |

The Compose database password `caprag` is a local demo value only.

## Recommended real setup

Ollama Cloud chat plus local Ollama embeddings with `bge-m3`.

Ollama Cloud is chat-only. As of 2026-12-29 the hosted catalog has no embedding models. The mock embedding is a lexical hash over tokens, so German questions against the English sample documents do not retrieve the right chunks. Cross-lingual retrieval needs a real multilingual embedding model. `bge-m3` is the multilingual model in the Ollama library.

Set the key in the environment, never in git.

1. Start the database, the app, and Ollama:

```bash
docker compose --profile ollama up --build
```

2. In a second terminal, pull the multilingual embedding model:

```bash
docker compose --profile ollama exec ollama ollama pull bge-m3
```

3. Stop the stack, set the key, and start again with Ollama Cloud chat and local `bge-m3` embeddings:

```bash
export OLLAMA_API_KEY=...   # your key, not committed
SPRING_PROFILES_ACTIVE=local-pgvector,ollama-cloud \
RAG_LLM_PROVIDER=ollama-cloud \
RAG_EMBEDDING_PROVIDER=ollama \
OLLAMA_EMBEDDING_MODEL=bge-m3 \
  docker compose --profile ollama up --build
```

Without Docker, start local Ollama, pull `bge-m3`, then:

```bash
export OLLAMA_API_KEY=...
RAG_LLM_PROVIDER=ollama-cloud \
RAG_EMBEDDING_PROVIDER=ollama \
OLLAMA_EMBEDDING_MODEL=bge-m3 \
  ./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2,ollama-cloud
```

Re-index after the first switch from mock embeddings. CI stays on the mock providers and does not need Ollama or a key.

## Provider matrix

Chat and embeddings are configured independently.

| Profile | Chat | Embeddings | Secret | Notes |
| --- | --- | --- | --- | --- |
| `mock` | deterministic stub | deterministic hash embedding | none | Tests and no-key demo only; not multilingual |
| `ollama` | local Ollama | local Ollama, recommended `bge-m3` | none | Optional Compose profile |
| `openai-compatible` | configurable HTTP endpoint | same endpoint or a second one | optional | LM Studio, vLLM, hosted APIs |
| `ollama-cloud` | `https://ollama.com` | local Ollama `bge-m3`, OpenAI-compatible, or mock | `OLLAMA_API_KEY` | Chat only; pair with `bge-m3` for German questions |

## Local start without Docker

Requirements: Java 21, Maven Wrapper, Node.js 22.

```bash
./mvnw -B verify
./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2
```

The H2 profile seeds the same synthetic documents on first start. CI stays on H2 and the mock providers and does not need Docker, a model, or a key.

## Optional local Ollama

```bash
docker compose --profile ollama up --build
./scripts/ollama-pull.sh
```

Then restart the app with local models:

```bash
SPRING_PROFILES_ACTIVE=local-pgvector,ollama \
RAG_LLM_PROVIDER=ollama RAG_EMBEDDING_PROVIDER=ollama \
  docker compose --profile ollama up --build
```

The app reaches the Ollama container at `http://ollama:11434`. The pull script loads `llama3.2` for chat and `bge-m3` for embeddings. After changing the embedding model, re-index the documents.

### Ollama Cloud chat with mock embeddings

This combination can answer English demo questions. It is not a cross-lingual setup:

```bash
export OLLAMA_API_KEY=...
SPRING_PROFILES_ACTIVE=local-pgvector,ollama-cloud \
RAG_LLM_PROVIDER=ollama-cloud \
RAG_EMBEDDING_PROVIDER=mock \
  docker compose up --build
```

## Configuration

Copy [`.env.example`](.env.example) for placeholders. The file contains no secrets. Export the variables in your shell; Compose also reads a local `.env` file if you create one.

| Variable | Default | Meaning |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `local-pgvector` in Compose | Spring profiles |
| `RAG_SEED_SAMPLE_DATA` | `true` for `local-h2` and `local-pgvector` | Load sample documents when the table is empty |
| `RAG_VECTOR_STORE` | `h2` / `pgvector` by profile | Vector store |
| `RAG_LLM_PROVIDER` | `mock` | `mock`, `ollama`, `openai-compatible`, or `ollama-cloud` |
| `RAG_EMBEDDING_PROVIDER` | `mock` | `mock`, `ollama`, or `openai-compatible` |
| `RAG_CHUNK_TARGET_TOKENS` | `600` | Window size in whitespace-separated words |
| `RAG_CHUNK_OVERLAP_TOKENS` | `80` | Words repeated at the start of the next chunk |
| `RAG_MAX_UPLOAD_BYTES` | `10485760` | Maximum accepted upload size |
| `RAG_RETRIEVAL_MIN_SCORE` | `0.25` | Minimum cosine score to treat a hit as context |
| `POSTGRES_URL` | `jdbc:postgresql://localhost:5432/caprag` | JDBC URL for `local-pgvector` |
| `POSTGRES_USER` | `caprag` | Database user |
| `POSTGRES_PASSWORD` | empty outside Compose | Database password |
| `OLLAMA_BASE_URL` | `http://localhost:11434` (`http://ollama:11434` in Compose) | Local Ollama |
| `OLLAMA_API_KEY` | empty | Required only for Ollama Cloud chat |
| `OPENAI_COMPATIBLE_BASE_URL` | empty | Any OpenAI-compatible HTTP endpoint |

## Build and test

```bash
./mvnw -B verify
```

GitHub Actions runs this command on H2 with mock providers. The optional pgvector Testcontainers check runs only when Docker is available and `CI` is unset.

## Status

Milestones M1 to M5 are in place. M6 is optional and not started.

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 Foundation and data model | Repo layout, CAP Java, CDS schema, mock roles, H2, CI | Done |
| M2 Ingestion and chunking | Markdown, text, PDF upload; chunking; status changes | Done |
| M3 Vector search and RAG core | Providers, `ask()`, citations, audit log | Done |
| M4 Fiori elements and UI5 chat | Local UI5 assets, no CDN | Done |
| M5 Operations and presentation | Docker Compose, sample documents, screenshots | Done |
| M6 Optional BTP adapters | HANA Cloud Vector Engine, SAP AI Core | Not started |

## Repository layout

```
db/                 CDS persistence model
srv/                CDS services and Java handlers
app/                Fiori elements admin and UI5 chat
docs/               Architecture notes, diagram, and screenshots
sample-data/        Synthetic demo documents
```

## License

The original source code in this repository is licensed under **Apache-2.0**. See [LICENSE](LICENSE) and [NOTICE](NOTICE).

SAP CAP and Fiori elements dependencies are **not** Apache-2.0. They keep SAP's licenses:

- CAP Java and the CDS tools: SAP Developer License 3.2 CAP
- `@sap/open.fe`: SAP Freeware License
- `sap.fe.base` and `sap.fe.controls`: SAP Developer License 3.2

Those SAP packages are fetched at build time. Built UI files are not committed. OpenUI5 itself is Apache-2.0. Details: [THIRD_PARTY.md](THIRD_PARTY.md).

Productive use of a CAP application is tied to SAP BTP or another SAP-licensed platform.

## Security and privacy

- No secrets in git. Configure keys through environment variables.
- Local audit rows use the mock users `admin` and `reader` only.
- A productive deployment must define retention and deletion for `QueryAuditLogs`.

## Roadmap

M6 is optional and later: an `mta.yaml` sketch for SAP BTP plus adapters for SAP HANA Cloud Vector Engine and SAP AI Core. It is not part of this revision.
