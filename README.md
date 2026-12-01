# AI-Powered Customer Support Chatbot

A customer support chatbot backend built with **Java 17, Spring Boot 3, PostgreSQL** and an **LLM API**. It keeps multi-turn conversations in a database, grounds answers in a FAQ knowledge base, and ships with a simple chat page and Python helper scripts.

## Highlights

- **LLM integration over REST**: a provider-agnostic `LlmClient` interface with an Anthropic Messages API implementation (Spring `RestClient`, timeouts, error mapping) and a mock provider, so the app runs and tests pass without an API key.
- **Contextual conversations**: each conversation is stored in PostgreSQL, and the most recent messages are sent to the model on every turn so replies stay in context.
- **FAQ grounding**: relevant FAQ entries are found by keyword matching and added to the system prompt, which keeps answers tied to company facts instead of guesses.
- **Resilient request flow**: the slow LLM call runs outside any database transaction; upstream failures return a clear `502` instead of a generic server error.
- **Clean layering**: controller, service, repository and DTO packages, centralized exception handling, Bean Validation and Flyway migrations.
- **Tested**: Mockito unit tests for the chat flow and FAQ matching, plus a MockMvc integration test on H2.

## Architecture

```
Browser / Python CLI ──REST──> Spring Boot API ──JPA──> PostgreSQL
                                   │
                                   └──HTTPS──> LLM provider (Anthropic API, or mock)
```

| Package | Responsibility |
|---|---|
| `controller` | REST endpoints, request validation |
| `service` | Chat orchestration, prompt building, FAQ retrieval |
| `llm` | `LlmClient` interface, Anthropic and mock implementations |
| `repository` / `entity` | Persistence for conversations, messages and FAQs |
| `exception` | Consistent JSON error responses |

## Run with Docker (easiest)

```bash
docker compose up --build
```

Open http://localhost:8080 for the chat page, or http://localhost:8080/swagger-ui.html for the API docs.

By default it runs in **mock mode** (canned replies, no key needed). To use a real model:

```bash
cp .env.example .env
# edit .env: LLM_PROVIDER=anthropic and ANTHROPIC_API_KEY=your-key
docker compose up --build
```

## Run locally

Prerequisites: JDK 17, Maven 3.9+, PostgreSQL 16 (or `docker compose up -d db`).

```bash
docker compose up -d db
mvn spring-boot:run

# optional: real LLM
export LLM_PROVIDER=anthropic
export ANTHROPIC_API_KEY=your-key
```

| Variable | Default | Purpose |
|---|---|---|
| `LLM_PROVIDER` | `mock` | `mock` or `anthropic` |
| `ANTHROPIC_API_KEY` | empty | Required when provider is `anthropic` |
| `LLM_MODEL` | `claude-sonnet-5-5` | Model name |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | local Postgres | Database connection |

## API overview

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/conversations` | Start a conversation |
| GET | `/api/conversations` | List conversations |
| GET | `/api/conversations/{id}/messages` | Full message history |
| POST | `/api/conversations/{id}/messages` | Send a message, get the assistant reply |
| DELETE | `/api/conversations/{id}` | Delete a conversation |
| POST / GET / DELETE | `/api/faqs` | Manage the FAQ knowledge base |

```bash
curl -X POST localhost:8080/api/conversations
curl -X POST localhost:8080/api/conversations/<id>/messages \
  -H 'Content-Type: application/json' \
  -d '{"content":"How long does shipping take?"}'
```

## Python scripts

```bash
pip install -r scripts/requirements.txt
python scripts/seed_faqs.py      # load sample FAQs into the running API
python scripts/chat_cli.py       # chat from the terminal
```

## Tests

```bash
mvn test
```

## Possible next steps

- Streaming replies to the browser (server-sent events)
- Embedding-based retrieval instead of keyword matching
- Authentication and per-user conversations
- Human handoff when the bot is unsure

## License

MIT
