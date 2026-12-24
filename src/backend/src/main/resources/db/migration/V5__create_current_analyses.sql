-- the latest analysis of every review, older model versions are not used in reports
create view current_analyses as
select distinct on (review_id) id, review_id, model_version, overall_polarity
from analyses
order by review_id, id desc;

create index aspect_results_negative_idx on aspect_results (analysis_id) where polarity = 'negative';
