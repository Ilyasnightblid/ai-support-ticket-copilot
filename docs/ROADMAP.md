# Roadmap / status

- [x] Back-end domain, security, REST API
- [x] Local analyser, dev set, evaluation; freeze; holdout set
- [x] RabbitMQ flow with retry and DLQ
- [x] Optional LLM adapter
- [x] Angular front-end and unit tests
- [x] Docker Compose, CI, secret scan
- [ ] Full verification (needs a Docker engine: not installed on this Mac, install approval pending)
- [x] README, docs/INTERVIEW.md
- [ ] Screenshots in the README

## State on 2026-12-25
Verified: 46 back-end unit tests, 19 front-end tests, `ng build`, evaluation, secret scan.
Not yet run: integration tests, `docker compose up`, `scripts/smoke-test.sh`, the UI in a browser, CI.
Next: with a Docker engine, run `mvn verify`, `docker compose up -d --build --wait`,
`scripts/smoke-test.sh`, check the UI at desktop and mobile widths, save screenshots in
`docs/screenshots/`, add them to the README, record the measured test count.
Proposed engine (awaiting the user's approval): `brew install colima docker docker-compose docker-buildx`,
`colima start --cpu 2 --memory 4`. Testcontainers with Colima needs
`DOCKER_HOST=unix://$HOME/.colima/default/docker.sock` and
`TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`.
