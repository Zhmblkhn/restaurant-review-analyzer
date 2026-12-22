alter table reviews add column analysis_attempts int not null default 0;

drop index reviews_pending_idx;
create index reviews_pending_idx on reviews (analysis_attempts, id) where processing_status = 'pending';
