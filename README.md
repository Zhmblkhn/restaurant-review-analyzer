# ReviewLens

**Development of a Web-Based User Review Analysis System to Support Managerial Decision-Making in Food Service Chains.**

## Project Overview
ReviewLens is an analytical B2B web platform designed for food-service chains. The system aggregates customer reviews from permitted sources and utilizes machine learning (Aspect-Based Sentiment Analysis) to analyze sentiment across six key operational metrics: food, service, price, atmosphere, cleanliness, and speed. 

The platform is specifically designed to process texts in Russian, Kazakh, and mixed languages (including code-switching within a single sentence). This provides branch managers and chain owners with precise, actionable insights rather than abstract star ratings.

## Team and Responsibilities
* **Dinmukhamed Zhambulkhan:** Frontend (React/TS), UX design, ML dataset preparation, NLP service development (Python/FastAPI).
* **Serik Aitkazyyev:** Backend (Spring Boot), Database design (PostgreSQL), RBAC (Role-Based Access Control) implementation, CSV import pipeline.
* **Academic Supervisor:** Orazova Arailym Zhanbolatkyzy.

## Technology Stack
* **Frontend:** React, TypeScript, Vite.
* **Backend:** Java (Spring Boot, Spring Security).
* **Database:** PostgreSQL (with Flyway migrations).
* **ML / NLP:** Python, FastAPI, XLM-R (Transformers), TF-IDF.

## Repository Structure
* `docs/` - Project documentation, requirements and research notes.
* `diagrams/` - Architectural diagrams (System Context, Use Cases, ERD, Component, Sequence) in PNG and source .drawio formats.
* `src/frontend/` - React + TypeScript web client.
* `src/backend/` - Spring Boot REST API and database migrations.
* `src/ml-service/` - FastAPI service for aspect-based sentiment analysis.
* `tests/` - Tests for the backend, frontend and ML service.

Environment files, trained models and raw data dumps are not stored in the repository.

## Documentation
* [Literature Review (RU/KK/Mixed ABSA)](docs/research/literature-review.md) and [BibTeX Bibliography](docs/research/ReviewLens-literature.bib)
* [Gold-Set Annotation Guide](docs/annotation-guide.md) and [Annotation JSON Schema](docs/annotation-schema.json)

## Local Startup
Docker with Compose is required.

1. Copy `.env.example` to `.env` and set your own `DB_PASSWORD` and `JWT_SECRET`. If port 8080 or 5432 is busy, change `SERVER_PORT` or `DB_PORT`.
2. Run `docker compose up --build`.
3. Open http://localhost:8080/health, the answer should be `{"status":"ok"}`.

The database is stored in the `db_data` volume and survives restarts. `docker compose down` stops the services, `docker compose down -v` also deletes the data.
The frontend and the ML service are in the `full` profile until their Dockerfiles are added: `docker compose --profile full up --build`.

### Demo data
Start the project, then run:

```
docker compose exec db sh -c 'psql -1 -v ON_ERROR_STOP=1 -U $POSTGRES_USER -d $POSTGRES_DB -f /demo/demo-data.sql'
```

It adds two chains with branches, reviews and users. The password is `demo12345`, running the command again does not create duplicates.

| Email | Role |
|---|---|
| `owner@demo.kz` | owner |
| `manager@demo.kz` | branch manager, branch BR-001 |
| `admin@demo.kz` | administrator |
| `owner2@demo.kz` | owner of the second chain |

## Documentation
* [API contract](docs/openapi.yaml)
* [ML service contract](docs/ml-service-api.yaml)
* [CSV format](docs/csv-format.md)
* [Database schema](docs/database.md)
* [Backend](src/backend/README.md)
* [Contributing rules](CONTRIBUTING.md)

## System Prototype (UX)
The interactive map-first prototype is available at the following link:
[Figma Prototype: ReviewLens](https://www.figma.com/proto/ipjaR2S6O2tREbeMLZ9ovc/ReviewLens-%E2%80%94-Astana-Branch-Analytics-UX-%7C-Bilingual-MVP?node-id=2-27&p=f&t=PothkLp4mmfbt0bp-1&scaling=min-zoom&content-scaling=fixed&page-id=0%3A1&starting-point-node-id=1%3A2)

## Project Status
* **Phase:** Architecture design and requirements analysis.
* Task tracking and project management are formally conducted via our repository's issue tracker: [GitHub Issues Board](https://github.com/Zhmblkhn/restaurant-review-analyzer/issues).