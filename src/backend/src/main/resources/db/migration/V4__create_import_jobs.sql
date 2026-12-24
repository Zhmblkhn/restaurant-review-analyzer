create table import_jobs (
    id             bigint generated always as identity primary key,
    branch_id      bigint       not null references branches (id),
    created_by     bigint       not null references users (id),
    file_name      varchar(255) not null,
    status         varchar(32)  not null default 'queued'
        check (status in ('queued', 'running', 'completed', 'completed_with_errors', 'failed')),
    total          int          not null default 0,
    accepted       int          not null default 0,
    duplicates     int          not null default 0,
    rejected       int          not null default 0,
    failure_reason varchar(500),
    created_at     timestamptz  not null default now(),
    finished_at    timestamptz
);

create index import_jobs_branch_idx on import_jobs (branch_id, id desc);
create index import_jobs_queue_idx on import_jobs (id) where status in ('queued', 'running');

-- the file is kept only until the job is finished
create table import_files (
    job_id  bigint primary key references import_jobs (id) on delete cascade,
    content bytea not null
);

create table import_job_errors (
    job_id     bigint        not null references import_jobs (id) on delete cascade,
    row_number int           not null,
    reason     varchar(1000) not null,
    primary key (job_id, row_number)
);
