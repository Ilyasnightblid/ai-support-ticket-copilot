# Design decisions

| # | Decision | Why | Cost |
|---|---|---|---|
| D1 | Analysis runs behind RabbitMQ, not in the request | An LLM call can take seconds and fail; ticket creation must not | One more service; eventual consistency in the UI |
| D2 | Publish after commit, plus a sweeper that republishes stale analyses | A consumer must never see an uncommitted ticket; a broker outage must not strand tickets | Possible duplicate messages (handled by D3). Lighter than a transactional outbox |
| D3 | Idempotency by `analysisRequestId` stored on the ticket, checked in both transactions, plus `@Version` | Redelivery and duplicates are normal with at-least-once delivery | A stale request's work is thrown away |
| D4 | AI call happens outside any database transaction | No connection held during slow I/O | Two short transactions instead of one |
| D5 | Local deterministic analyser first, LLM adapter optional | Free, offline, reproducible, testable. Evaluated on a dev split (tunable) and a holdout split written after the analyser was frozen | Limited understanding; English only |
| D6 | Human approval is mandatory; an approved reply is immutable | The model can be wrong; accountability via the audit trail | Slower than auto-reply |
| D7 | JWT stateless auth, user reloaded on each request | No server session, yet disabling a user takes effect immediately | One indexed query per request |
| D8 | No JWT secret in the repo: random one generated if `JWT_SECRET` is unset | One-command demo without committed secrets | Tokens expire on restart when unset |
| D9 | Integration tests on real PostgreSQL and RabbitMQ (Testcontainers) | H2 and mocked brokers hide real behaviour | Tests need a Docker engine |
| D10 | Angular 17 as requested | Matches the other portfolio projects | Angular 17 is out of long-term support |
| D11 | Demo mode is a build configuration with file replacement and a mock interceptor | Show the UI without a server; none of it ships in the default build | The mock repeats some role rules and can drift from the API |
