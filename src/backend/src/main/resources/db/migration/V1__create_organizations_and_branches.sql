create table organizations (
    id         bigint generated always as identity primary key,
    name       varchar(255) not null unique,
    created_at timestamptz  not null default now()
);

create table branches (
    id              bigint generated always as identity primary key,
    organization_id bigint       not null references organizations (id),
    -- code of the branch in CSV files
    external_code   varchar(64)  not null,
    name            varchar(255) not null,
    address         varchar(500) not null,
    latitude        numeric(9, 6) check (latitude between -90 and 90),
    longitude       numeric(9, 6) check (longitude between -180 and 180),
    status          varchar(16)  not null default 'active' check (status in ('active', 'archived')),
    created_at      timestamptz  not null default now(),
    unique (organization_id, external_code),
    check ((latitude is null) = (longitude is null))
);
