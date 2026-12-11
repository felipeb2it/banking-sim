create table credit_cards (
    id               uuid           primary key,
    account_id       uuid           not null,
    holder_name      varchar(120)   not null,
    brand            varchar(20)    not null,
    last_four_digits varchar(4)     not null,
    expiration       varchar(7)     not null,
    credit_limit     numeric(19, 2) not null,
    available_limit  numeric(19, 2) not null,
    due_day          integer        not null,
    status           varchar(10)    not null,
    created_at       timestamp(6) with time zone not null,
    version          bigint         not null
);

create index idx_credit_cards_account on credit_cards (account_id);

create table purchases (
    id             uuid           primary key,
    card_id        uuid           not null references credit_cards (id),
    merchant       varchar(100)   not null,
    amount         numeric(19, 2) not null,
    installments   integer        not null,
    status         varchar(10)    not null,
    decline_reason varchar(30),
    created_at     timestamp(6) with time zone not null,
    version        bigint         not null
);

create index idx_purchases_card_created on purchases (card_id, created_at desc);

create table invoices (
    id              uuid           primary key,
    card_id         uuid           not null references credit_cards (id),
    reference_month varchar(7)     not null,
    closing_date    date           not null,
    due_date        date           not null,
    status          varchar(10)    not null,
    total_amount    numeric(19, 2) not null,
    paid_at         timestamp(6) with time zone,
    created_at      timestamp(6) with time zone not null,
    version         bigint         not null,
    constraint uk_invoices_card_month unique (card_id, reference_month)
);

create index idx_invoices_status_closing on invoices (status, closing_date);

create table invoice_items (
    id                 uuid           primary key,
    invoice_id         uuid           not null references invoices (id),
    purchase_id        uuid           not null references purchases (id),
    description        varchar(100)   not null,
    installment_number integer        not null,
    total_installments integer        not null,
    amount             numeric(19, 2) not null
);

create index idx_invoice_items_invoice on invoice_items (invoice_id);
