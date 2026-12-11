create table accounts (
    id              uuid           primary key,
    agency          varchar(4)     not null,
    number          varchar(10)    not null unique,
    holder_name     varchar(120)   not null,
    holder_document varchar(11)    not null unique,
    balance         numeric(19, 2) not null,
    created_at      timestamp(6) with time zone not null,
    version         bigint         not null
);

create table account_entries (
    id            uuid           primary key,
    account_id    uuid           not null references accounts (id),
    type          varchar(10)    not null,
    amount        numeric(19, 2) not null,
    balance_after numeric(19, 2) not null,
    description   varchar(140)   not null,
    reference_id  varchar(64)    not null,
    created_at    timestamp(6) with time zone not null,
    version       bigint         not null,
    constraint uk_account_entries_reference unique (account_id, type, reference_id)
);

create index idx_account_entries_account_created on account_entries (account_id, created_at desc);
