# support service

Customer-support bot for shop owners. A website or app widget sends a customer question, and the service answers from the shop's own FAQs using local embeddings. It is free to run and never calls a paid API.

Python 3.15, FastAPI, SQLAlchemy, Postgres with pgvector, Ollama (`bge-m3`).

## Status

Running skeleton with `/health`. Chat, FAQ and review features are being ported from the Spring Boot reference version.

## How it works

1. The customer's question is embedded with Ollama (`bge-m3`, handles Khmer, Chinese and English).
2. The service finds the closest FAQ of that shop by cosine similarity.
3. If the score is at or above the threshold (default `0.65`), it returns the stored answer.
4. Otherwise it returns a handoff message in the customer's language and adds the question to the owner's review queue.
5. The owner approves an answer, which becomes a new FAQ. The bot never learns without owner approval.

## Run

Start the infrastructure and Ollama first:

```bash
ollama pull bge-m3
```

Then, from `services/support`:

```bash
uv sync
uv run uvicorn support.main:app --reload --port 8001
```

Check it: http://localhost:8001/health. Interactive API docs: http://localhost:8001/docs.

## Configuration

| Variable          | Default                                                       |
| ----------------- | ------------------------------------------------------------- |
| `DB_URL`          | `postgresql+psycopg://support:support@localhost:5434/support` |
| `OLLAMA_URL`      | `http://localhost:11434`                                      |
| `EMBEDDING_MODEL` | `bge-m3`                                                      |
| `MATCH_THRESHOLD` | `0.65`                                                        |
| `ADMIN_KEY`       | none (admin routes reject everything if empty)                |

Inside Docker, use `http://host.docker.internal:11434` for `OLLAMA_URL`.

## Planned: tinh AI

The same chat will also search products ("earbuds under $50") and answer order status questions. See [the architecture](../../docs/architecture.md#tinh-ai-chatbot).

## Planned endpoints

The contract is `contracts/support.openapi.yaml`.

Widget (header `X-Shop-Key`):

- `POST /api/shops/{shopId}/chat`
- `POST /api/shops/{shopId}/chats/{chatId}/rating`

Admin (header `X-Admin-Key`):

- `POST /api/admin/shops`
- `GET`, `POST`, `DELETE /api/admin/shops/{shopId}/faqs`
- `GET /api/admin/shops/{shopId}/suggestions?status=PENDING`
- `POST /api/admin/shops/{shopId}/suggestions/{id}/approve` and `/reject`

## Layout

```
src/support/
  main.py        app and routes
  config.py      settings from env
  db.py          SQLAlchemy engine and session
  models.py      shops, faqs, chat_logs, suggestions
  matching.py    embedding and threshold logic
  handoff.py     km / zh / en handoff messages
tests/
```

## Tests

```bash
uv run pytest
```

Tests use a fake embedder, so they run without Ollama.

## Tuning

The threshold needs tuning on 50 to 100 real customer questions. Too low gives wrong answers, too high sends too many questions to the owner.
