alter table claims
    add column refund_amount bigint not null default 0;

alter table claim_items
    add column refund_amount bigint not null default 0;
