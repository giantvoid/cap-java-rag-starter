# Architecture

This note describes the intended shape of the starter. Milestones M1 and M2
deliver the CAP Java skeleton, the CDS model, mock roles, the H2 profile,
and local ingestion with chunking. Retrieval, providers, and the UI arrive
in later milestones.

## Goals

- Enterprise Java and SAP CAP as the application core
- Document-grounded answers with citations, not an open-ended chatbot
- Local, license-free startup: no SAP account and no cloud bill
- No CDN or other third-party assets at runtime

## Runtime (target)

```
Browser (Fiori elements admin + UI5 chat, assets served locally)
        |
        | OData V4
        v
CAP Java / Spring Boot
  KnowledgeAdminService  (@requires: KnowledgeAdmin)
  KnowledgeChatService   (@requires: KnowledgeReader, action ask)
        |
        v
RAG core: parse, chunk, retrieve, cite, audit
        |
        +-- LlmProvider / EmbeddingProvider
        |     mock | local Ollama | OpenAI-compatible | Ollama Cloud (chat)
        +-- VectorStore
              H2 in-memory fallback | PostgreSQL + pgvector
```

## Current M2 surface

| Path | Role | Status in M2 |
| --- | --- | --- |
| `/api/admin` | `KnowledgeAdmin` | Documents (draft), media upload, chunks, audit logs, `reindex` |
| `/api/chat` | `KnowledgeReader` | `ask` action stub until M3 |

CAP Java serves OData V4 under a protocol base path. The base path is set to
`/`, and the service `@path` values are relative (`api/admin`, `api/chat`),
so the public URLs match the specification. The CAP Fiori preview is disabled
because its default UI5 host is a CDN.

Mock users for local runs: `admin` (`KnowledgeAdmin`, `KnowledgeReader`) and
`reader` (`KnowledgeReader`). They have no passwords.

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
6. Stores a SHA-256 hash of the source bytes
7. Sets status `PROCESSING`, then `INDEXED` or `FAILED`

An unchanged hash on an already indexed document skips rechunking. `INDEXED`
in M2 means text extracted and chunked. Embeddings are milestone M3.

## Provider profiles

| Profile | LLM | Embeddings | Secret |
| --- | --- | --- | --- |
| `mock` | deterministic stub | deterministic stub | none |
| `ollama` | `http://localhost:11434` | local embedding model | none |
| `openai-compatible` | configurable base URL | same endpoint or a second one | optional |
| `ollama-cloud` | `https://ollama.com` with bearer key | local Ollama, OpenAI-compatible, or mock | `OLLAMA_API_KEY` |

Ollama Cloud, verified on 2026-12-29:

- Native API: `https://ollama.com/api`, header `Authorization: Bearer`
- OpenAI-compatible chat: `https://ollama.com/v1`
- `GET https://ollama.com/api/tags` lists chat/completion models only
- `POST https://ollama.com/v1/embeddings` returns 404

M3 will keep chat and embedding providers independent. Ollama Cloud can
answer chat while embeddings come from local Ollama, an OpenAI-compatible
endpoint, or the mock.

## Data

`Documents`, `DocumentChunks`, and `QueryAuditLogs` follow the CDS sketch in
the project specification. `embeddingJson` keeps vectors readable on H2.
A native `vector` column is reserved for pgvector.

## UI constraint

The UI will ship OpenUI5 assets from the application itself. Fiori elements
on OpenUI5 needs `@sap/open.fe`, which is under the SAP Freeware License,
not Apache-2.0. See [THIRD_PARTY.md](../THIRD_PARTY.md).
