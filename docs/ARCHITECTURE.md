# Architecture

```
Angular 17 (nginx) --/api--> Spring Boot API --JPA--> PostgreSQL (schema owned by Flyway)
                                 |  publish after commit            ^
                                 v                                  |
                             RabbitMQ --> analysis consumer --------+--> AiAnalysisService
                                 |                                       (local | llm)
                                 +--> dead-letter queue (after 3 failed attempts)
```

## Back-end packages (`com.ilyas.copilot`)
| Package | Content |
|---|---|
| `domain` | JPA entities and enums; ticket state transitions live in `Ticket` |
| `repo` | Spring Data repositories |
| `service` | use cases: tickets, users, metrics, audit |
| `messaging` | event, publisher, consumer, processor, failure recoverer, stale-analysis sweeper |
| `ai` | `AiAnalysisService`, local analyser, optional LLM adapter |
| `web` | REST controllers, DTOs, exception handling |
| `security` | JWT issue/verify, authentication filter |
| `config` | security, RabbitMQ, OpenAPI, demo data |

## State model
`status`: NEW → ANALYSING → ANALYSED → IN_PROGRESS → RESOLVED.
`analysisStatus`: PENDING → RUNNING → DONE, or FAILED (ticket returns to NEW; an agent can retry
the analysis or handle the ticket manually).

## Roles
- REQUESTER: create tickets; see own tickets and approved replies only (never analysis, draft, audit).
- AGENT: all tickets; edit/approve drafts, assign, start, resolve, re-run analysis.
- ADMIN: everything an agent can, plus users and metrics.

## Front end
`core/` (services, interceptor, guards), `shared/`, `pages/`, and `demo/` (mock API, only in the
`demo` build configuration).
