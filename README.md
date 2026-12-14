# AI-Powered Smart Expense Tracker (Java + SQL + Gen AI + RAG)

**Live demo:** [https://smart-expense-tracker-ophq.onrender.com](https://smart-expense-tracker-ophq.onrender.com) (free hosting, so the first load after a quiet spell can take about a minute)

Built for Cognizant GenC Skill Cluster 1: Java, ANSI SQL, HTML/CSS/JavaScript, Gen AI.

## What it does
Log expenses, see SQL-driven analytics, and ask questions in plain English. A router sends each question down one of two paths:

| Question type | Path | Example |
|---|---|---|
| Numbers from your records | **Text-to-SQL** (LLM writes a query, `SqlGuard` validates it, then it runs) | "How much did I spend on food last month?" |
| Content of uploaded notes/receipts | **RAG** (embed, search pgvector, answer from context with sources) | "What was the pharmacy bill about?" |

## Features
1. Expense CRUD with categories.
2. Analytics in SQL: monthly totals with a window-function running total, category breakdown with `GROUP BY` and `HAVING`.
3. Gen AI assistant with a router, Text-to-SQL and RAG.
4. Document upload: sliding-window chunking (200 words, 40 overlap), embeddings, pgvector storage.
5. Charts (Chart.js) and a responsive UI with light and dark modes.

## Tools
| Layer | Tool | Why |
|---|---|---|
| Backend | Java 17, Spring Boot 3.3 | Layered REST API |
| Data access | `JdbcTemplate` | Hand-written SQL you can explain |
| Database | PostgreSQL + pgvector | One store for rows and vectors |
| Frontend | HTML, CSS, vanilla JS, Chart.js | Matches the cluster |
| Gen AI | OpenAI-compatible API via `java.net.http.HttpClient` | No SDK lock-in |
| Tests | JUnit 5 | Guard and chunking tests |

## Run it
1. Install Java 17, Maven and PostgreSQL with the pgvector extension.
2. `createdb expenses`, then `psql expenses -f db/schema.sql -f db/seed.sql`
3. Set environment variables: `LLM_API_KEY` (required), plus optionally `LLM_BASE_URL`, `LLM_CHAT_MODEL`, `LLM_EMBEDDING_MODEL`, `DB_USER`, `DB_PASSWORD`.
4. `mvn spring-boot:run`, then open http://localhost:8080
5. `mvn test` runs the guard and chunking tests.

If you change the embedding model, update `VECTOR(1536)` in `db/schema.sql` to its dimension.

## Structure
```
db/                      schema.sql, seed.sql
src/main/java/.../       ExpenseController, AssistantController, AssistantService (router),
                         SqlGuard, RagService, LlmClient
src/main/resources/      application.properties, static/ (index.html, style.css, app.js)
src/test/java/.../       SqlGuardTest
```

## Safety design (good interview material)
- LLM SQL runs only if it is one `SELECT`, uses whitelisted tables, has no write keywords or comments, and contains `:uid`, which is bound server-side so users cannot read other users' rows.
- RAG retrieval is filtered by `user_id`; the answer prompt tells the model to treat retrieved text as untrusted data.
- API keys come from environment variables only.

## Known gaps (build these next)
- **Auth:** user is taken from the `X-User-Id` header for demo purposes. Replace with Spring Security + JWT and BCrypt before real use.
- Use a read-only database role for the Text-to-SQL path.
- Add PDF/OCR receipts, an HNSW index on `document_chunks.embedding`, hybrid search, and Mockito tests for services.

## Week-by-week plan
1. Schema, CRUD, seed data. 2. Analytics SQL + charts. 3. LLM client + Text-to-SQL + guard. 4. Upload, chunking, embeddings. 5. Router, sources, tests. 6. Auth, README polish, GitHub with screenshots and an ER diagram.

## Interview talking points
- Why Text-to-SQL for numbers and RAG for text; why RAG alone fails at exact sums.
- Chunk size/overlap trade-offs; cosine distance (`<=>`).
- How `SqlGuard` blocks injection from model output; its limits (a read-only DB role is the real backstop).
