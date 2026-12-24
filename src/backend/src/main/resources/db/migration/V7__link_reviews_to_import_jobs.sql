-- Shows which import added a review, so the job can show how far the analysis of its reviews is.
-- Reviews added before this migration have no job.
alter table reviews add column import_job_id bigint references import_jobs (id) on delete set null;

create index reviews_import_job_idx on reviews (import_job_id, processing_status) where import_job_id is not null;
