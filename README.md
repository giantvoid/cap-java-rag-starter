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

**Milestones M1 and M2 are in place. Later milestones are not.**

| Milestone | Scope | Status |
| --- | --- | --- |
| M1 Foundation and data model | Repo layout, CAP Java, CDS schema, mock roles, H2, CI | Done |
| M2 Ingestion and chunking | Markdown, text, PDF upload; chunking; status changes | Done in this revision |
| M3 Vector search and RAG core | Providers, `ask()`, citations, audit log | Not started |
| M4 Fiori elements and UI5 chat | Local UI5 assets, no CDN | Not started |
| M5 Operations and presentation | Docker Compose, sample documents, screenshots | Not started |
| M6 Optional BTP adapters | HANA Cloud Vector Engine, SAP AI Core | Not started |

M2 accepts Markdown, plain text, and PDF. Text is extracted locally
(Apache PDFBox for PDF), split into overlapping chunks, and stored with a
SHA-256 content hash, section title, and page number. `reindex` runs that
pipeline. `INDEXED` currently means “text extracted and chunked”; embeddings
arrive in M3. `ask` remains a stub and does not call an LLM.

Roadmap note for M3: Ollama Cloud can serve chat. As of 2026-12-29 the hosted
catalog has no embedding models, so embeddings must come from local Ollama,
an OpenAI-compatible endpoint, or the deterministic mock. Chat and embedding
providers are configured independently.

## Requirements

- Java 21
- Maven 3.9.14 or newer (the Maven Wrapper in this repo pins 3.9.16)
- Node.js 22 (used by the CDS build)

No API key is required for the build or for CI.

## Build and test

```bash
./mvnw -B verify
```

## Run locally with H2

```bash
./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Then open:

- Admin service: <http://localhost:8080/api/admin>
- Chat service: <http://localhost:8080/api/chat>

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

Chunk size, overlap, and the upload limit are environment variables. Copy
[`.env.example`](.env.example) if you want the later provider settings in one
place. The file contains placeholders only.

| Variable | Default | Meaning |
| --- | --- | --- |
| `RAG_CHUNK_TARGET_TOKENS` | `600` | Window size in whitespace-separated words |
| `RAG_CHUNK_OVERLAP_TOKENS` | `80` | Words repeated at the start of the next chunk |
| `RAG_MAX_UPLOAD_BYTES` | `10485760` | Maximum accepted upload size |

## Configuration profiles

| Profile | Purpose | Available now |
| --- | --- | --- |
| `local-h2` | In-memory H2, mock users | Yes |
| `mock` | Deterministic LLM and embeddings for tests | Config only; providers in M3 |
| `ollama` | Local Ollama, no key | Config only; providers in M3 |
| `openai-compatible` | Any OpenAI-compatible HTTP endpoint | Config only; providers in M3 |
| `ollama-cloud` | Hosted Ollama chat; needs `OLLAMA_API_KEY` | Config only; providers in M3 |

Ollama Cloud chat uses a bearer API key against `https://ollama.com/api` or
the OpenAI-compatible base URL `https://ollama.com/v1`. Embeddings stay on
local Ollama, an OpenAI-compatible endpoint, or the mock. CI never needs the
key.

## Repository layout

```
db/                 CDS persistence model
srv/                CDS services and Java handlers
app/                UI5 apps (M4)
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
