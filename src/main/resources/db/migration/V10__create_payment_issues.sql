-- 결제 이슈: 사람이 확인해야 하는 결제 문제
create table payment_issues
(
    id                  bigint auto_increment primary key,
    type                varchar(30)  not null,
    status              varchar(20)  not null,
    portone_payment_id  varchar(100) not null,
    order_id            bigint       null,
    amount              bigint       not null,
    reason              varchar(200) not null,
    idempotency_key     varchar(256) not null,
    claim_request       text         null,
    attempt_count       int          not null,
    last_error          varchar(500) null,
    last_attempted_at   datetime(6)  not null,
    resolved_at         datetime(6)  null,
    created_at          datetime(6)  not null,
    updated_at          datetime(6)  not null,
    version             bigint       not null default 0,
    constraint uk_payment_issue_idempotency_key unique (idempotency_key)
);

create index idx_payment_issue_status on payment_issues (status, id);
create index idx_payment_issue_order on payment_issues (order_id, status);
