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
| `JWT_SECRET` | none | key for signing tokens, at least 32 characters, required |
| `JWT_TTL` | 8h | token lifetime |
| `CORS_ALLOWED_ORIGINS` | http://localhost:5173 | frontend addresses |
| `ML_SERVICE_URL` | http://localhost:8000 | address of the ML service |
| `ML_MODEL_VERSION` | empty | model to use, the default one if empty |

Tests start their own PostgreSQL in Docker, so Docker has to be running.

## Packages

| Package | Contents |
|---|---|
| `analysis` | work with the ML service |
| `controller` | REST endpoints |
| `dto` | request and response bodies |
| `importer` | reading and saving CSV files |
| `security` | tokens and the current user |
| `exception` | errors and their HTTP responses |
| `config` | Spring configuration |
| `service` | business rules and transactions |
| `repository` | database access |
| `model` | JPA entities and enums |

## Access rules

| | Owner | Branch manager | Administrator |
|---|---|---|---|
| Branches | all in the chain | assigned | all in the chain |
| Reviews and analytics | all in the chain | assigned | no |
| Import CSV | yes | if `can_import` is set | yes |
| Manage branches and users | yes | no | yes |

A user never sees data of another chain. The user and the role are read from the database on every request, so a blocked account loses access at once. `AccessService` is the only place that decides which branches are available.

## Import

`POST /v1/import-jobs` checks the header, saves the file and answers right away with the job id. `ImportWorker` looks for queued jobs every two seconds and runs them one by one. Reviews and the job result are saved in one transaction, so a failed job leaves nothing behind. Jobs interrupted by a restart start again.

The file format is described in [docs/csv-format.md](../../docs/csv-format.md).

## Analysis

Imported reviews have the status `pending`. `AnalysisWorker` sends them to the ML service in batches of 16 and saves the results. The contract is in [docs/ml-service-api.yaml](../../docs/ml-service-api.yaml).

- If the service is down, reviews wait and nothing is lost.
- If it answers with an error, the reviews are repeated one by one. After three attempts a review gets the status `failed`.
- To send failed reviews again, run `update reviews set processing_status = 'pending', analysis_attempts = 0 where processing_status = 'failed'`.
