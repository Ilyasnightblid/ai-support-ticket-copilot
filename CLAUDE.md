# AI Support Ticket Copilot — project memory

Read this first, then `docs/ARCHITECTURE.md`, `docs/DECISIONS.md`, `docs/ROADMAP.md`. Keep them up to date.

## Who it is for
M2 student building a portfolio project to defend in PFE interviews (France). Code and docs in English
(CV line in French). Talk to the user in Moroccan Darija written with Latin letters.

## Hard rules
- Never push, never add a git remote, never create the GitHub repository. The user does it.
- No co-author or AI attribution trailer in any commit. Author = the repo-local git identity.
- No secrets in the repository; `.env.example` only.
- Never state an accuracy, test count or behaviour that was not measured or run.
- The holdout evaluation set is frozen: never tune the analyser against it (see DECISIONS D5).
- Do not install Docker/Colima (declined by the user); Docker checks happen in GitHub Actions.
- Ask before installing software; keep resource use on the user's Mac low.

## Layout
- `backend/` Java 17, Spring Boot 3 (Maven). Package `com.ilyas.copilot`.
- `frontend/` Angular 17: `src/app/{core,shared,pages}`.
- `docs/`, `docker-compose.yml`, `.github/workflows/ci.yml`, `scripts/`.

## Commands
- Back-end tests (need a Docker engine): `JAVA_HOME=/opt/homebrew/opt/openjdk@17 mvn -f backend/pom.xml verify`
- Evaluation: `JAVA_HOME=/opt/homebrew/opt/openjdk@17 mvn -f backend/pom.xml test -Dtest=LocalAnalyserEvaluationTest`
- Front-end: `cd frontend && npm test` / `npm run build`
- Everything: `docker compose up --build`
- Front end with mock data (no Docker): `cd frontend && npm run start:demo`
- Karma on this Mac: set `CHROME_BIN` to the Playwright `chrome-headless-shell`
- Secret scan: `scripts/secret-scan.sh`
