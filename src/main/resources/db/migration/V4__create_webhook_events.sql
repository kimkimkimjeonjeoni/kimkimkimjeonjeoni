create table webhook_events
(
    id                 bigint auto_increment
        primary key,
    webhook_id         varchar(100)                                                         not null,
    type               varchar(100)                                                         not null,
    portone_payment_id varchar(100)                                                         null,
    payload            text                                                                 not null,
    status             enum ('CHECK_REQUIRED', 'FAILED', 'IGNORED', 'PROCESSED', 'RECEIVED') not null,
    reason             varchar(500)                                                         null,
    created_at         datetime(6)                                                          not null,
    updated_at         datetime(6)                                                          not null,
    constraint uk_webhook_events_webhook_id
        unique (webhook_id)
);

create index idx_webhook_events_status on webhook_events (status);
