# AI Support Ticket Copilot

A support-desk application where every new ticket is analysed in the background: it is classified,
given a priority, summarised, routed to a team and answered with a **draft**. Nothing reaches the
requester until a human agent has reviewed, edited if needed and approved it. It is built with Java 17,
Spring Boot 3, RabbitMQ, PostgreSQL and Angular 17, runs entirely on your machine, and needs no paid
AI key: a deterministic local analyser does the work by default, and a language model can be plugged in.

## Screenshots

Taken from the Angular application in **demo mode** (fictitious data in the browser, no server).

| Review and approve a draft | Ticket list |
|---|---|
| ![Ticket detail with AI analysis panel and editable draft](docs/screenshots/ticket-review.png) | ![Ticket list with filters](docs/screenshots/tickets-agent.png) |

| Metrics | Mobile |
|---|---|
| ![Metrics page with charts](docs/screenshots/metrics.png) | <img src="docs/screenshots/mobile-ticket.png" alt="Ticket detail on a phone" width="260"> |

## Architecture

```mermaid
flowchart LR
    UI[Angular 17<br/>served by nginx] -->|REST + JWT| API[Spring Boot API]
    API -->|JPA| DB[(PostgreSQL<br/>Flyway)]
    API -->|publish after commit| X{{tickets exchange}}
    X --> Q[[ticket.analysis]]
    Q --> C[Analysis consumer]
    C -->|analyse| AI[AiAnalysisService<br/>local or LLM]
    C -->|store analysis and draft| DB
    Q -.->|after 3 failed attempts| DLQ[[ticket.analysis.dlq]]
```

## How the asynchronous flow works

```mermaid
sequenceDiagram
    participant R as Requester
    participant A as API
    participant M as RabbitMQ
    participant W as Consumer
    participant H as Agent
    R->>A: POST /api/tickets
    A->>A: save ticket (NEW), commit
    A->>M: analysis requested (ticket id, request id)
    A-->>R: 201, without waiting for any analysis
    M->>W: deliver
    W->>A: ANALYSING (transaction 1)
    W->>W: analyse, outside any transaction
    W->>A: analysis + draft, ANALYSED (transaction 2)
    H->>A: review, edit, approve (IN_PROGRESS)
    A-->>R: the approved reply becomes visible
    H->>A: resolve (RESOLVED)
```

- **Idempotent:** each ticket holds the id of its current analysis request; a redelivered or outdated
  message changes nothing.
- **Retries:** three attempts with back-off, then the ticket is marked *failed* and the message goes to
  the dead-letter queue. An agent can request a new analysis or handle the ticket by hand.
- **No stranded ticket:** a sweeper republishes analyses that never finished.

## Run it

Requirements: Docker with Compose.

```bash
docker compose up --build
```

| What | Where |
|---|---|
| Application | http://localhost:4200 |
| Swagger UI | http://localhost:4200/swagger-ui.html |
| RabbitMQ management (`guest` / `guest`) | http://localhost:15672 |

### Front end only: demo mode

No Docker, no back end, only Node:

```bash
cd frontend
npm ci
npm run start:demo
```

Open http://localhost:4200 and sign in with one of the e-mails below and the password `demo`.
Demo mode is a separate build configuration: the default build contains none of its code. The six
initial tickets carry the output of the real local analyser; **tickets you create get a fixed
placeholder analysis**, since no analysis runs in the browser.

### Demo accounts

With Docker, the password for all of them is `demo-pass-2026` (override with `DEMO_PASSWORD`). They exist
only when demo data is enabled, and every port is bound to `127.0.0.1`: this setup is a local demo, not a deployment.

| Email | Role | Can |
|---|---|---|
| `admin@demo.local` | ADMIN | everything, plus users and metrics |
| `agent@demo.local` | AGENT | review, edit and approve drafts, assign, resolve |
| `requester@demo.local` | REQUESTER | create tickets, see own tickets and approved replies |
| `requester2@demo.local` | REQUESTER | second requester, to check isolation |

### Using a language model (optional)

Copy `.env.example` to `.env`, set `AI_MODE=llm`, `LLM_API_KEY`, and `LLM_PROVIDER=anthropic` or
`openai` (with `LLM_MODEL` and `LLM_BASE_URL` for any Chat Completions compatible endpoint).
The title and description of each ticket are then sent to that provider. The adapter is covered by tests
against a simulated server; it has not been run against a live provider.

## API overview

All routes except login require `Authorization: Bearer <token>`.

| Method and path | Who | Purpose |
|---|---|---|
| `POST /api/auth/login`, `GET /api/auth/me` | anyone / signed in | authentication |
| `GET /api/tickets`, `GET /api/tickets/{id}` | signed in | list and read, filtered by role |
| `POST /api/tickets` | signed in | create a ticket |
| `PUT /api/tickets/{id}/draft`, `POST …/approve` | agent, admin | edit and approve the reply |
| `PUT …/assignee`, `POST …/start`, `…/resolve`, `…/reanalyse` | agent, admin | handle the ticket |
| `GET /api/tickets/{id}/audit` | agent, admin | who did what, and when |
| `GET /api/users/staff` | agent, admin | people a ticket can be assigned to |
| `GET`, `POST /api/users`, `PUT /api/users/{id}/enabled` | admin | user management |
| `GET /api/metrics` | admin | dashboard figures |

## Evaluation of the local analyser

150 synthetic English tickets, labelled by hand, in
[`backend/src/test/resources/evaluation`](backend/src/test/resources/evaluation). The analyser was tuned
on the 90 *dev* tickets and committed **before** the 60 *holdout* tickets were written; it was not
changed afterwards.

| Split | Tickets | Category accuracy | Priority, exact | Priority within one level |
|---|---|---|---|---|
| dev (used for tuning) | 90 | 96.7 % | 91.1 % | 100 % |
| **holdout (never tuned on)** | 60 | **58.3 %** | **48.3 %** | **95.0 %** |
| trivial baseline on holdout | 60 | 15.0 % (one category) | 43.3 % (always MEDIUM) | |

Read the holdout line. The gap to the dev line shows that keyword rules fit the wording they were written
for and miss new wording; feature requests are the worst case (1 of 8). Exact priority is barely better
than always answering MEDIUM. This is why the output is a suggestion that a human checks, and it is the
baseline a trained model would have to beat. The data is synthetic, written by one author, and small.

Reproduce (writes `backend/target/evaluation-report.md`, including every mistake):

```bash
mvn -f backend/pom.xml test -Dtest=LocalAnalyserEvaluationTest
```

## Tests

| Command | What it covers |
|---|---|
| `mvn -f backend/pom.xml verify` | unit tests; REST and security integration tests and the RabbitMQ flow on real PostgreSQL and RabbitMQ (needs Docker); JaCoCo report in `target/site/jacoco` |
| `npm test` in `frontend/` | components, services, guards and interceptor (needs Chrome) |
| `scripts/smoke-test.sh` | end-to-end check of a running stack |
| `scripts/secret-scan.sh` | key-like strings in tracked files and history |

GitHub Actions runs all four on every push, the smoke test against the Docker Compose stack.

## Design decisions

| Decision | Trade-off |
|---|---|
| **RabbitMQ** between ticket creation and analysis | Creation stays fast and survives analyser failures, at the price of one more service and eventual consistency. In-memory `@Async` would lose work on restart. |
| **Human in the loop** | A wrong automatic reply costs more than a review. Approval is enforced by the server and audited. |
| **Local analyser first, LLM optional** | Free, offline, reproducible and testable, but limited, as the figures above show. |
| **Idempotency by request id** plus optimistic locking | At-least-once delivery becomes harmless without a table of processed messages. |
| **Publish after commit and a sweeper** | Simpler than a transactional outbox; may publish twice, which is harmless. |
| **JWT, user reloaded on each request** | No server session, yet disabling an account is immediate, for one query per request. |

More in [docs/DECISIONS.md](docs/DECISIONS.md) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Known limits

- English only. No attachments, no e-mail sending: "send" means "visible to the requester".
- No refresh token, no login rate limiting; the token lives in `sessionStorage`.
- Angular 17 no longer receives security fixes and `npm audit` reports issues in it; upgrade before any
  real deployment.
- Dead-lettered messages are kept for inspection but not replayed automatically.

## License

[MIT](LICENSE)
