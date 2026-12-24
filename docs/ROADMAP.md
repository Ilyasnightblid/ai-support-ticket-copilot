# Roadmap / status

- [x] Back-end domain, security, REST API
- [x] Local analyser, dev set, evaluation; freeze; holdout set
- [x] RabbitMQ flow with retry and DLQ
- [x] Optional LLM adapter
- [x] Angular front-end and unit tests
- [x] Docker Compose, CI, secret scan
- [x] README, docs/INTERVIEW.md, demo mode, screenshots
- [x] First CI run on GitHub: integration tests, Docker Compose, smoke test (all green)

## State on 2026-12-25
Verified on the user's Mac (no Docker): 46 back-end unit tests, 23 front-end tests, both Angular builds,
evaluation, secret scan. On a temporary copy with H2 instead of PostgreSQL and a direct call instead of
RabbitMQ: the 9 API/security integration tests and `scripts/smoke-test.sh` (this found and led to fixing
a 403-as-401 bug). UI checked in headless Chrome in demo mode, desktop and 390 px.

First CI run on GitHub (commit 21b912c): all four jobs green (secrets, backend `mvn verify` with the
integration tests on real PostgreSQL and RabbitMQ, frontend, end-to-end on Docker Compose).
https://github.com/Ilyasnightblid/ai-support-ticket-copilot/actions/runs/51688240828
Still not verified: the LLM adapter against a live provider; the UI against the real back end in a browser.

## Possible next steps
A better classifier measured on a new holdout set; Angular upgrade; transactional outbox.
