create table pix_keys (
    id         uuid         primary key,
    type       varchar(10)  not null,
    key_value  varchar(77)  not null unique,
    account_id uuid         not null,
    owner_name varchar(120) not null,
    created_at timestamp(6) with time zone not null,
    version    bigint       not null
);

create index idx_pix_keys_account on pix_keys (account_id);

create table pix_transfers (
    id               uuid           primary key,
    end_to_end_id    varchar(32)    not null unique,
    idempotency_key  varchar(64)    unique,
    payer_account_id uuid           not null,
    payer_name       varchar(120)   not null,
    payee_account_id uuid           not null,
    payee_name       varchar(120)   not null,
    payee_key        varchar(77)    not null,
    amount           numeric(19, 2) not null,
    description      varchar(140),
    charge_id        uuid,
    status           varchar(10)    not null,
    failure_reason   varchar(64),
    created_at       timestamp(6) with time zone not null,
    finished_at      timestamp(6) with time zone,
    version          bigint         not null
);

create index idx_pix_transfers_payer on pix_transfers (payer_account_id, created_at desc);
create index idx_pix_transfers_payee on pix_transfers (payee_account_id, created_at desc);

create table pix_charges (
    id                  uuid           primary key,
    txid                varchar(35)    not null unique,
    receiver_key        varchar(77)    not null,
    receiver_account_id uuid           not null,
    receiver_name       varchar(120)   not null,
    amount              numeric(19, 2) not null,
    description         varchar(140),
    status              varchar(10)    not null,
    expires_at          timestamp(6) with time zone not null,
    transfer_id         uuid,
    paid_at             timestamp(6) with time zone,
    created_at          timestamp(6) with time zone not null,
    version             bigint         not null
);
