# Database

PostgreSQL 16. The schema is created by Flyway migrations from `src/backend/src/main/resources/db/migration`. An applied migration is never edited, every change is a new file.

```mermaid
erDiagram
    organizations ||--o{ branches : has
    organizations ||--o{ users : has
    users ||--o{ user_branches : "is assigned"
    branches ||--o{ user_branches : "is assigned"
    branches ||--o{ sources : has
    sources ||--o{ reviews : gives
    branches ||--o{ reviews : receives
    reviews ||--o{ analyses : "is analyzed by"
    analyses ||--o{ aspect_results : contains
    branches ||--o{ import_jobs : has
    users ||--o{ import_jobs : starts
    import_jobs ||--o| import_files : "waits with"
    import_jobs ||--o{ import_job_errors : reports
    import_jobs |o--o{ reviews : adds

    organizations {
        bigint id PK
        varchar name UK
    }
    branches {
        bigint id PK
        bigint organization_id FK
        varchar external_code "unique in organization"
        varchar name
        varchar address
        numeric latitude
        numeric longitude
        varchar status
    }
    users {
        bigint id PK
        bigint organization_id FK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar role
        boolean enabled
    }
    user_branches {
        bigint user_id PK, FK
        bigint branch_id PK, FK
        boolean can_import
    }
    sources {
        bigint id PK
        bigint branch_id FK
        varchar platform "unique in branch"
        varchar external_location_id
        boolean enabled
    }
    reviews {
        bigint id PK
        bigint source_id FK
        bigint branch_id FK
        varchar external_id "unique in source"
        varchar author
        date review_date
        varchar language
        numeric rating
        text text
        varchar content_hash
        varchar processing_status
        int analysis_attempts
        bigint import_job_id FK "null for old reviews"
    }
    analyses {
        bigint id PK
        bigint review_id FK
        varchar model_version "unique for review"
        varchar overall_polarity
        timestamptz processed_at
    }
    aspect_results {
        bigint id PK
        bigint analysis_id FK
        varchar aspect_code "unique in analysis"
        varchar polarity
        numeric confidence
    }
    import_jobs {
        bigint id PK
        bigint branch_id FK
        bigint created_by FK
        varchar file_name
        varchar status
        int total
        int accepted
        int duplicates
        int rejected
        varchar failure_reason
        timestamptz created_at
        timestamptz finished_at
    }
    import_files {
        bigint job_id PK, FK
        bytea content
    }
    import_job_errors {
        bigint job_id PK, FK
        int row_number PK
        varchar reason
    }
```

## Decisions

- **Organization** is a restaurant chain. All data belongs to exactly one organization.
- **Sentiment is stored in `analyses`, not in `reviews`.** A new model version adds a new row and the old result stays, so models can be compared.
- **An aspect without a row was not mentioned.** It is not the same as `neutral`.
- **Duplicates.** A review with an external id is unique inside its source. A review without one is compared by the hash of its text, date and branch.
- **`reviews.branch_id` repeats the branch of the source** so that filters by branch do not need a join. A composite foreign key does not let them differ.
- **Fixed lists** (aspects, languages, roles) are `check` constraints with the same values as in `openapi.yaml`.
- **Import queue.** `import_jobs` is also the queue for the background worker, a separate message broker is not needed. The uploaded file is deleted when the job is finished.
- **`reviews.import_job_id`** shows which import added a review, so the job can show how far the analysis of its reviews is. If a job is deleted, its reviews stay.
- **Reports use the view `current_analyses`**, it keeps only the latest analysis of every review.
