#!/usr/bin/env bash
# Pull the local Ollama models used by the optional Compose profile.
set -euo pipefail
docker compose --profile ollama exec ollama ollama pull "${OLLAMA_CHAT_MODEL:-llama3.2}"
docker compose --profile ollama exec ollama ollama pull "${OLLAMA_EMBEDDING_MODEL:-nomic-embed-text}"
