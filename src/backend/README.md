# ReviewLens backend

Spring Boot REST API. Requires JDK 21, Maven is downloaded by the wrapper.

```
./mvnw spring-boot:run
./mvnw test      # tests only
./mvnw verify    # tests and Checkstyle, same as in CI
```

On Windows use `mvnw.cmd`. The API starts on http://localhost:8080, check it with `GET /health`.

## Configuration

Settings come from environment variables or from a `.env` file in the repository root.
Copy `.env.example` to `.env` and set your own values before the first start.

| Variable | Default | Meaning |
|---|---|---|
| `SERVER_PORT` | 8080 | API port |
| `DB_HOST`, `DB_PORT` | localhost, 5432 | PostgreSQL address |
| `DB_NAME`, `DB_USER` | reviewlens | database and user |
| `DB_PASSWORD` | none | database password, required |

Tests start their own PostgreSQL in Docker, so Docker has to be running.

## Packages

| Package | Contents |
|---|---|
| `controller` | REST endpoints |
| `service` | business rules and transactions |
| `repository` | database access |
| `model` | JPA entities and enums |
