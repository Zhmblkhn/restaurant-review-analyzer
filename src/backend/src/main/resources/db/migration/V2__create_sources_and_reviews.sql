create table sources (
    id                   bigint generated always as identity primary key,
    branch_id            bigint      not null references branches (id),
    platform             varchar(16) not null check (platform in ('2gis', 'google', 'dataset', 'other')),
    -- id of the branch page on the platform, if there is one
    external_location_id varchar(255),
    enabled              boolean     not null default true,
    unique (branch_id, platform),
    unique (id, branch_id)
);

create table reviews (
    id                bigint generated always as identity primary key,
    source_id         bigint      not null,
    branch_id         bigint      not null,
    external_id       varchar(255),
    author            varchar(255),
    review_date       date        not null,
    language          varchar(16) not null default 'uncertain'
        check (language in ('ru', 'kk', 'mixed_ru_kk', 'uncertain')),
    rating            numeric(2, 1) check (rating between 1 and 5),
    text              text        not null,
    content_hash      varchar(64) not null,
    processing_status varchar(16) not null default 'pending'
        check (processing_status in ('pending', 'analyzed', 'failed', 'skipped')),
    created_at        timestamptz not null default now(),
    -- the source has to belong to the same branch
    foreign key (source_id, branch_id) references sources (id, branch_id),
    unique (source_id, external_id)
);

-- reviews without an external id are compared by content
create unique index reviews_content_hash_key on reviews (branch_id, content_hash) where external_id is null;
create index reviews_branch_date_idx on reviews (branch_id, review_date);
create index reviews_pending_idx on reviews (id) where processing_status = 'pending';

create table analyses (
    id               bigint generated always as identity primary key,
    review_id        bigint       not null references reviews (id) on delete cascade,
    model_version    varchar(100) not null,
    overall_polarity varchar(16) check (overall_polarity in ('positive', 'neutral', 'negative')),
    processed_at     timestamptz  not null default now(),
    unique (review_id, model_version)
);

create table aspect_results (
    id          bigint generated always as identity primary key,
    analysis_id bigint      not null references analyses (id) on delete cascade,
    aspect_code varchar(16) not null
        check (aspect_code in ('food', 'service', 'price', 'atmosphere', 'cleanliness', 'speed')),
    polarity    varchar(16) not null check (polarity in ('positive', 'neutral', 'negative')),
    confidence  numeric(4, 3) check (confidence between 0 and 1),
    unique (analysis_id, aspect_code)
);
