# CAP Java RAG Starter

Reference application for an **Enterprise Knowledge Assistant**: employees ask
questions against internal policies and product manuals, and the service
answers only from those documents, with citations.

This repository is a public portfolio project by
[Andriy Makarevych](https://andriy-makarevych.de), senior freelance developer
in Cologne (Enterprise Java, SAP BTP / CAP / UI5, AI and RAG).

German overview: [README.de.md](README.de.md).

## What this is

A compact SAP CAP Java starter that will combine:

- CAP Java on Spring Boot
- Document ingestion and chunking
- Retrieval-augmented generation with source citations and an audit log
- Fiori elements administration and a small UI5 chat view
- Local operation without an SAP license, an SAP account, or cloud costs

The demo domain uses invented documents from a fictional industrial company
(travel policy, IT security policy, product handbook). No real personal data.

## Status

**Milestones M1 to M4 are in place. Later milestones are not.**

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 Foundation and data model | Repo layout, CAP Java, CDS schema, mock roles, H2, CI | Done |
| M2 Ingestion and chunking | Markdown, text, PDF upload; chunking; status changes | Done |
| M3 Vector search and RAG core | Providers, `ask()`, citations, audit log | Done |
| M4 Fiori elements and UI5 chat | Local UI5 assets, no CDN | Done in this revision |
| M5 Operations and presentation | Docker Compose, sample documents, screenshots | Not started |
| M6 Optional BTP adapters | HANA Cloud Vector Engine, SAP AI Core | Not started |

M4 adds a Fiori elements admin UI for documents, upload, re-index, and the
audit log, plus a UI5 chat view that shows answers with their sources. UI5
is bundled at build time and served by the application.

M3 embeds chunks, searches by cosine similarity, and answers `ask()` with
structured citations (document, section, excerpt, score). If retrieval finds
no source above the score threshold, the service returns a no-context
fallback and does not invent an answer. Every question writes a
`QueryAuditLogs` row.

The default H2 start uses a deterministic mock LLM and mock embeddings, so
CI and a first local run need no API key. Chat and embeddings are configured
independently. Ollama Cloud can serve chat; embeddings then come from local
Ollama, an OpenAI-compatible endpoint, or the mock.

## Requirements

- Java 21
- Maven 3.9.14 or newer (the Maven Wrapper in this repo pins 3.9.16)
- Node.js 22 (used by the CDS build)

No API key is required for the build or for CI.

## Build and test

```bash
./mvnw -B verify
```

The optional pgvector integration test runs only when Docker is available and
`CI` is unset. GitHub Actions stays on H2 and the mock providers.

## Run locally with H2

```bash
./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Then open:

- Landing page: <http://localhost:8080/>
- Fiori elements admin: <http://localhost:8080/admin/index.html>
- Audit log: <http://localhost:8080/admin/index.html#/QueryAuditLogs>
- UI5 chat: <http://localhost:8080/chat/index.html>
- Admin service: <http://localhost:8080/api/admin>
- Chat service: <http://localhost:8080/api/chat>

The UI is built during `./mvnw -B verify` and served by the same Spring Boot
process. Sign in with the mock users below.

Local mock users (no password):

| User | Roles |
| --- | --- |
| `admin` | `KnowledgeAdmin`, `KnowledgeReader` |
| `reader` | `KnowledgeReader` |

Example:

```bash
curl -u admin: http://localhost:8080/api/admin/Documents
curl -u reader: -H 'Content-Type: application/json' \
  -d '{"question":"What is the travel approval limit?","topK":3}' \
  http://localhost:8080/api/chat/ask
```

Upload a Markdown file through the draft-enabled admin service:

```bash
curl -u admin: -H 'Content-Type: application/json' \
  -d '{"title":"Travel Policy","fileName":"travel-policy.md","mimeType":"text/markdown"}' \
  http://localhost:8080/api/admin/Documents
# PUT the file bytes to .../Documents(ID=<id>,IsActiveEntity=false)/content
# then POST .../Documents(ID=<id>,IsActiveEntity=false)/KnowledgeAdminService.draftActivate
```

Copy [`.env.example`](.env.example) for chunking, retrieval, and provider
placeholders. The file contains no secrets.

| Variable | Default | Meaning |
| --- | --- | --- |
| `RAG_CHUNK_TARGET_TOKENS` | `600` | Window size in whitespace-separated words |
| `RAG_CHUNK_OVERLAP_TOKENS` | `80` | Words repeated at the start of the next chunk |
| `RAG_MAX_UPLOAD_BYTES` | `10485760` | Maximum accepted upload size |
| `RAG_RETRIEVAL_MIN_SCORE` | `0.25` | Minimum cosine score to treat a hit as context |
| `RAG_LLM_PROVIDER` | `mock` | `mock`, `ollama`, `openai-compatible`, or `ollama-cloud` |
| `RAG_EMBEDDING_PROVIDER` | `mock` | `mock`, `ollama`, or `openai-compatible` |

## Configuration profiles

| Profile | Purpose | Available now |
| --- | --- | --- |
| `local-h2` | In-memory H2, mock users, in-process vector search | Yes |
| `mock` | Deterministic LLM and embeddings | Yes |
| `ollama` | Local Ollama chat and embeddings, no key | Yes |
| `openai-compatible` | Any OpenAI-compatible HTTP endpoint | Yes |
| `ollama-cloud` | Hosted Ollama chat; needs `OLLAMA_API_KEY` | Yes |
| `local-pgvector` | PostgreSQL + pgvector store | Store ready; Compose in M5 |

Ollama Cloud chat uses a bearer API key against `https://ollama.com/api`.
As of 2026-12-29 the hosted catalog has no embedding models, so the
`ollama-cloud` profile keeps embeddings on local Ollama unless
`RAG_EMBEDDING_PROVIDER` is set to `openai-compatible` or `mock`. CI never
needs the key.

## Repository layout

```
db/                 CDS persistence model
srv/                CDS services and Java handlers
app/                Fiori elements admin and UI5 chat
docs/               Architecture notes
sample-data/        Synthetic demo documents (M5)
```

## License

Original code in this repository: Apache-2.0. See [LICENSE](LICENSE) and
[NOTICE](NOTICE).

SAP CAP libraries are **not** Apache-2.0. They are under the
SAP Developer License 3.2 CAP. Productive use of a CAP application is tied
to SAP BTP or another SAP-licensed platform. Details: [THIRD_PARTY.md](THIRD_PARTY.md).

## Security and privacy

- No secrets in git. Configure keys through environment variables.
- Local audit rows use the mock users `admin` and `reader` only.
- A productive deployment must define retention and deletion for `QueryAuditLogs`.
