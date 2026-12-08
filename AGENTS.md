# Repository Guidelines

## Project structure

- `backend/`: Quarkus/Kotlin API that stores the single current clip. Production code lives in `src/main/kotlin`,
  the web page in `src/main/resources/META-INF/resources`, and tests in `src/test/kotlin`.
- `clients/linux/`: `clipboard-share` CLI for Wayland and its installer.
- `clients/dms/clipboardShare/`: DankMaterialShell plugin; it only runs the CLI and reports the outcome.
- `infra/1_LOCAL/`: local Docker Compose setup; `infra/2_PROD/`: the compose file CI deploys to `docker.home`.

## Commands

- Backend: `cd backend && ./gradlew quarkusDev`, `./gradlew test`, `./gradlew build`.
- Full stack: `cd infra/1_LOCAL && docker compose up --build`.
- Clients: `shellcheck clients/linux/clipboard-share clients/linux/install.sh`.

## Style

- Kotlin uses four spaces, constructor injection, descriptive names, and one main type per file.
- Test through the HTTP API with business-case names.
- The CLI owns all clipboard and server logic; the DMS plugin stays a thin launcher.
- Never commit tokens or clipboard contents.
