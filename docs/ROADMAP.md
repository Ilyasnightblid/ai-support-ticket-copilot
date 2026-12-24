# Roadmap / status

- [x] Back-end domain, security, REST API
- [x] Local analyser, dev set, evaluation; freeze; holdout set
- [x] RabbitMQ flow with retry and DLQ
- [x] Optional LLM adapter
- [x] Angular front-end and unit tests
- [x] Docker Compose, CI, secret scan
- [x] README, docs/INTERVIEW.md, demo mode, screenshots
- [ ] First CI run on GitHub (after the user pushes): integration tests, Docker Compose, smoke test

## State on 2026-12-25
Verified on the user's Mac (no Docker): 46 back-end unit tests, 23 front-end tests, both Angular builds,
evaluation, secret scan. On a temporary copy with H2 instead of PostgreSQL and a direct call instead of
RabbitMQ: the 9 API/security integration tests and `scripts/smoke-test.sh` (this found and led to fixing
a 403-as-401 bug). UI checked in headless Chrome in demo mode, desktop and 390 px.

Never run: `AnalysisFlowIntegrationTest` (retry, dead-letter queue), anything on real PostgreSQL or
RabbitMQ, the Dockerfiles, nginx, Compose, CI. The user declined installing Docker.
Next: read the first CI run and fix what fails.
