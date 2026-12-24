create table users (
    id              bigint generated always as identity primary key,
    organization_id bigint       not null references organizations (id),
    email           varchar(255) not null unique check (email = lower(email)),
    password_hash   varchar(100) not null,
    full_name       varchar(255) not null,
    role            varchar(16)  not null check (role in ('owner', 'branch_manager', 'administrator')),
    enabled         boolean      not null default true,
    created_at      timestamptz  not null default now()
);

create index users_organization_idx on users (organization_id);

-- branches assigned to a manager
create table user_branches (
    user_id    bigint  not null references users (id) on delete cascade,
    branch_id  bigint  not null references branches (id),
    can_import boolean not null default false,
    primary key (user_id, branch_id)
);
