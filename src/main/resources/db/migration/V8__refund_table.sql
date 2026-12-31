create table refunds
(
    id                      bigint auto_increment primary key,
    payment_id              bigint       not null,
    claim_id                bigint       not null,
    amount                  bigint       not null,
    portone_cancel_id       varchar(100) not null,
    refunded_at             datetime(6)  not null,
    created_at              datetime(6)  not null,
    constraint uk_refund_claim unique (claim_id)
);

create index idx_refund_payment_id on refunds (payment_id);

-- 클레임 중복 요청 방지
alter table claims
    add column idempotency_key varchar(36) null,
    add column request_hash    varchar(64) null,
    add constraint uk_clm_customer_idempotency_key unique (customer_id, idempotency_key);
