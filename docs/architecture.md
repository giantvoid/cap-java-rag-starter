# Architecture

This note describes the starter after milestones M1 to M5: CAP Java,
ingestion, vector search, the RAG `ask()` path, the local UI5 applications,
and Docker Compose packaging.

## Goals

- Enterprise Java and SAP CAP as the application core
- Document-grounded answers with citations, not an open-ended chatbot
- Local, license-free startup: no SAP account and no cloud bill
- No CDN or other third-party assets at runtime

## Runtime (target)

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

`ask()` uses the same embedding provider and vector store, then calls the LLM. Static copies: [architecture.png](architecture.png), [architecture.svg](architecture.svg). Mermaid source: [architecture.mmd](architecture.mmd). The PNG and SVG were generated locally with Mermaid CLI. GitHub renders the Mermaid block above; the application does not call an external diagram service.

## Current M5 surface

| Path | Role | Status in M5 |
| --- | --- | --- |
| `/` | public landing page | Links to admin, audit, and chat |
| `/admin/index.html` | `KnowledgeAdmin` | Fiori elements List Report and Object Page |
| `/admin/index.html#/QueryAuditLogs` | `KnowledgeAdmin` | Query audit log |
| `/chat/index.html` | `KnowledgeReader` | UI5 chat with citations |
| `/api/admin` | `KnowledgeAdmin` | Documents, media upload, chunks, audit logs, `reindex` |
| `/api/chat` | `KnowledgeReader` | `ask` with retrieval, citations, and audit |

CAP Java serves OData V4 under a protocol base path. The base path is set to
`/`, and the service `@path` values are relative (`api/admin`, `api/chat`),
so the public URLs match the specification. The CAP Fiori preview is disabled
because its default UI5 host is a CDN. The CAP index page is disabled so the
process serves the bundled UI from the classpath instead of the `app/`
sources.

Mock users for local runs: `admin` (`KnowledgeAdmin`, `KnowledgeReader`) and
`reader` (`KnowledgeReader`). They have no passwords.

Static UI files are public so the browser can load the local OpenUI5 assets.
OData services stay authenticated.

## Ingestion

`Documents.content` is a CAP media field (`LargeBinary`). After an active
document is created or updated, or when `reindex` is called, the ingestion
pipeline:

1. Reads the uploaded bytes, or `rawContent` when no file is stored
2. Rejects types other than Markdown, plain text, and PDF
3. Extracts text locally (PDFBox 3, one section per page)
4. Splits Markdown on ATX headings and keeps the heading as `sectionTitle`
5. Writes overlapping chunks (`rag.chunking.target-tokens` /
   `overlap-tokens`; a token is a whitespace-separated word)
6. Embeds each chunk and stores the vector
7. Stores a SHA-256 hash of the source bytes
8. Sets status `PROCESSING`, then `INDEXED` or `FAILED`

An unchanged hash on an already indexed document skips rechunking when the
chunks already have embeddings. `INDEXED` means the document is searchable.

## Retrieval and answering

`ask(question, topK)` embeds the question, searches the `VectorStore`, and
keeps hits at or above `rag.retrieval.min-score`. The language model sees a
numbered source list and is instructed to answer only from that list, citing
used sources as `[1]`, `[2]`. If the sources do not contain the answer, the
model must reply with the sentinel `NO_CONTEXT`. The service also treats a
short decline such as "There is not enough context." as no context. In that
case it returns `hasSufficientContext = false`, no citations, and audit
status `NO_CONTEXT`. Retrieval scores alone are not treated as proof that
the sources answer the question.

If the model cites `[n]`, only those sources are returned. If it answers
without numeric citations, the retrieved hits stay attached.

Every call writes `QueryAuditLogs` with status `OK`, `NO_CONTEXT`, or
`ERROR`.

## Provider profiles

| Profile | LLM | Embeddings | Secret |
| --- | --- | --- | --- |
| `mock` | deterministic stub | deterministic hash embedding | none; tests and demo only |
| `ollama` | `http://localhost:11434` | local embedding model, recommended `bge-m3` | none |
| `openai-compatible` | configurable base URL | same endpoint or a second one | optional |
| `ollama-cloud` | `https://ollama.com` with bearer key | local Ollama, OpenAI-compatible, or mock | `OLLAMA_API_KEY` |

Chat and embeddings are independent (`RAG_LLM_PROVIDER`,
`RAG_EMBEDDING_PROVIDER`). The mock embedding is a lexical hash over English
tokens. It is enough for CI and the no-key demo, and it does not retrieve
German questions against the English sample documents. Cross-lingual
retrieval needs a real multilingual embedding model such as Ollama `bge-m3`.
After changing the embedding model, re-index the documents.

Ollama Cloud, verified on 2026-12-29:

- Native API: `https://ollama.com/api`, header `Authorization: Bearer`
- OpenAI-compatible chat: `https://ollama.com/v1`
- `GET https://ollama.com/api/tags` lists chat/completion models only
- `POST https://ollama.com/v1/embeddings` returns 404

## Vector stores

| Store | When | How |
| --- | --- | --- |
| H2 / in-process | default, `local-h2`, CI | `embeddingJson` plus cosine similarity in Java |
| pgvector | `local-pgvector` | native `vector` column in `rag_chunk_vectors` |

`docker compose up --build` starts the application and PostgreSQL with
pgvector. On first start the application applies `schema-postgres.sql` and,
when `RAG_SEED_SAMPLE_DATA` is true, loads the synthetic files from
`sample-data/`. The optional Testcontainers check is skipped in CI and when
Docker is unavailable.

## Data

`Documents`, `DocumentChunks`, and `QueryAuditLogs` follow the CDS sketch in
the project specification. `embeddingJson` keeps vectors readable on H2.

## UI constraint

The Maven build runs the UI5 Tooling, writes the result to
`srv/src/main/resources/static/`, and serves those files from Spring Boot.
Bootstrap scripts point at local `resources/sap-ui-core.js`. Theme fonts
come from the bundled `sap_horizon` library.

The repository's own source code is Apache-2.0. SAP CAP and Fiori elements
dependencies keep SAP's licenses. Fiori elements on OpenUI5 needs
`@sap/open.fe`, which is under the SAP Freeware License, not Apache-2.0.
The chat view uses OpenUI5 only.
`@sap/open.fe` collection shims omit framework libraries, so the UI build
writes a small `ui5.yaml` into each Fiori package before compiling themes.
`sap.fe.base` and `sap.fe.controls` are not part of that collection; they are
downloaded as `@sapui5` packages and vendored as normal UI5 libraries so the
OpenUI5 theme build can see them.
See [THIRD_PARTY.md](../THIRD_PARTY.md).

`npm run check:ui` fails the build when a built page loads an external
`http(s)` script, stylesheet, font, or image.
