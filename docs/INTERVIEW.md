# Interview preparation

Fifteen likely questions. For each: what to say, and where to look. Read the file before you quote it.
Paths are relative to `backend/src/main/java/com/ilyas/copilot/` unless they start with a folder name.

## 1. Walk me through what happens when a ticket is created.
- `POST /api/tickets` saves the ticket (`NEW`, analysis `PENDING`) and an audit event in one transaction.
- Only after the commit is a message with the ticket id and a request id sent to RabbitMQ.
- A consumer marks it `ANALYSING`, runs the analyser, then stores analysis and draft as `ANALYSED`.
- The API answered long before; the UI polls until the status changes.
- Look: `web/TicketController`, `service/TicketService#create`, `messaging/TicketEventPublisher`,
  `messaging/AnalysisConsumer`, `messaging/AnalysisProcessor`.

## 2. Why a message queue instead of just calling the analyser?
- A model call is slow and can fail; the user's request should depend on neither.
- The queue buffers bursts, survives a restart of the application and gives retries and a dead-letter queue.
- Honest trade-off: one more service to run, and the UI is only eventually consistent. For the local
  analyser alone a queue would be overkill; it is there for the slow, unreliable case.
- Why not `@Async`? Work queued in memory is lost when the process stops.

## 3. The same message arrives twice. What happens?
- RabbitMQ delivers *at least once*, so this is normal.
- Each ticket stores the id of its current analysis request. `claimForAnalysis` and `completeAnalysis`
  refuse a request that is finished or superseded.
- Two consumers at the same instant: `@Version` makes one commit fail; its retry then sees the work done.
- A unique constraint on `ticket_analysis.ticket_id` is the last line of defence.
- Look: `domain/Ticket`, `db/migration/V1__schema.sql`, test `ignoresDuplicateAndStaleMessages`.

## 4. How do retries and the dead-letter queue work?
- Three attempts in the consumer, with 1 s then 2 s of back-off (`application.yml`).
- Then the recoverer flags the ticket `FAILED`, records it and rejects the message without requeue;
  RabbitMQ routes it to `ticket.analysis.dlq` because of the queue's dead-letter arguments.
- An agent can click "Analyse again" (new request id) or handle the ticket by hand.
- Limit to admit: retries block that consumer thread, and nothing replays the DLQ automatically.
- Look: `messaging/DeadLetteringRecoverer`, `config/RabbitConfig`.

## 5. What if the broker is down when the ticket is created, or the app dies mid-analysis?
- The ticket is already committed. A sweeper republishes analyses still `PENDING` or `RUNNING` after
  two minutes. Duplicates are harmless (question 3).
- The textbook alternative is a transactional outbox; the sweeper is simpler and enough here.
- A crash mid-analysis also leaves the message unacknowledged, so RabbitMQ redelivers it.
- Look: `messaging/StaleAnalysisSweeper`.

## 6. Where are your transaction boundaries, and why?
- `AnalysisProcessor` uses two short transactions with the analysis *between* them, so no database
  connection is held while waiting for a model.
- `AuditService.record` uses `Propagation.MANDATORY`: an action and its trace commit together.
- `@TransactionalEventListener(AFTER_COMMIT)` avoids a consumer reading a ticket that does not exist yet.

## 7. How is the API secured?
- Login checks a BCrypt hash and returns a signed JWT holding only the user id, valid 8 hours.
- A filter verifies it and reloads the user, so disabling an account works immediately.
- Rules are in `config/SecurityConfig` (by path) and `@PreAuthorize` (by method).
- CSRF protection is off because authentication is a header, not a cookie.
- Limits to admit: no refresh token, no rate limit on login, token kept in `sessionStorage`
  (readable by injected script; an HttpOnly cookie would need CSRF protection instead).

## 8. How do you stop a requester from seeing other people's data?
- The list query always filters on the requester; analysis filters are ignored for them.
- Someone else's ticket returns 404, not 403, so ids cannot be probed.
- One class decides what each role sees. Unapproved drafts are never serialised for a requester.
- Angular guards only shape navigation; the server is what enforces this.
- Look: `service/TicketSpecifications`, `service/TicketMapper`, `TicketApiIntegrationTest`.

## 9. How does your "AI" actually work?
- Say it plainly: the default analyser is **not** machine learning. It is weighted keyword lists,
  a point score for priority, one extracted sentence for the summary and a template for the draft.
- It is free, offline, deterministic and explainable, and it is the baseline any model must beat.
- A language model can be plugged in behind the same interface.
- Look: `ai/LocalAnalysisService`, `ai/Lexicon`, `ai/PriorityScorer`, `ai/DraftTemplates`.

## 10. How accurate is it? How did you measure?
- 150 synthetic tickets: 90 to tune on, 60 written after the analyser was committed, never tuned on.
- Holdout: **58.3 %** category, **48.3 %** exact priority, 95.0 % within one level.
  Dev: 96.7 % and 91.1 %.
- The gap is the lesson: keywords fit the phrasing they were written for and miss new phrasing
  (feature requests: 1 of 8). Exact priority barely beats "always MEDIUM" (43.3 %).
- Limits: synthetic data, English only, one author labelled and built, small sample
  (60 tickets means roughly ±12 points).
- Next step: a trained classifier or a model, compared on a **new** holdout.
- Look: `backend/src/test/java/.../ai/LocalAnalyserEvaluationTest`, `resources/evaluation/`.

## 11. How would a language model plug in, and what are the risks?
- Set `AI_MODE=llm` and a key. `AnthropicClient` asks for output matching a JSON schema;
  `LlmAnalysisService` still validates it.
- Risks: prompt injection in a ticket (the model has no tools, its output is a draft a human approves),
  personal data leaving the system (only title and description are sent, which may still contain it),
  cost, latency, and answers that are wrong but confident.
- Honest: the adapter is tested against a simulated server, not against a live provider.

## 12. Why human-in-the-loop?
- A wrong reply sent automatically costs more than a few seconds of review.
- Enforced by the server: only `approve` makes a reply visible, and it is then immutable.
- The audit trail stores who, when and the exact text; the metrics count drafts sent unchanged,
  which is a real-world quality signal for the analyser.
- Look: `domain/Reply`, `service/TicketService#approve`.

## 13. What do your tests prove?
- Unit tests: state machine, services, analyser, LLM adapter, processor idempotency.
- Integration tests on real PostgreSQL and RabbitMQ: role access, the queue flow, retry, DLQ.
- Front end: approval stays disabled until review, polling, guards, interceptor.
- Why not H2 or a mocked broker: they do not behave like the real ones.
- Look: `backend/src/test/`, `frontend/src/app/**/*.spec.ts`.

## 14. What would break with 100 times more tickets?
- Search uses `LIKE '%…%'`: needs a full-text or trigram index.
- Metrics load all approved replies into memory: move the aggregation to SQL.
- One consumer thread: raise listener concurrency and run several instances (the sweeper would then
  need a lock).
- UI polling: replace with server-sent events.
- Ticket volumes would also justify paginating the audit trail.

## 15. What was the hardest part, or what would you do differently?
Answer with your own experience after reading the code. Candidates you can defend:
- Making redelivery harmless (question 3).
- Accepting a weak holdout score instead of tuning on the test data.
- Differently: outbox instead of sweeper, a trained classifier, refresh tokens, Angular 18 or later
  (17 no longer receives security fixes).
