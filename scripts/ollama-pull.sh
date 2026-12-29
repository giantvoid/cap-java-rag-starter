#!/usr/bin/env bash
# Pull the local Ollama models used by the optional Compose profile.
# Chat defaults to llama3.2. Embeddings default to the multilingual model bge-m3.
set -euo pipefail
docker compose --profile ollama exec ollama ollama pull "${OLLAMA_CHAT_MODEL:-llama3.2}"
docker compose --profile ollama exec ollama ollama pull "${OLLAMA_EMBEDDING_MODEL:-bge-m3}"
