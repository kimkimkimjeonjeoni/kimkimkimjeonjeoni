create table admin_logs
(
    success       bit                      not null,
    actor_id      bigint                   not null,
    created_at    datetime(6)              not null,
    id            bigint auto_increment
        primary key,
    target_id     bigint                   null,
    http_method   varchar(10)              null,
    actor_name    varchar(30)              not null,
    target_type   varchar(30)              null,
    ip            varchar(45)              null,
    action        varchar(50)              not null,
    description   text                     null,
    error_message text                     null,
    request_uri   varchar(255)             null,
    actor_role    enum ('ADMIN', 'SELLER') not null
);

create index idx_admin_log_action
    on admin_logs (action, created_at);

create index idx_admin_log_actor
    on admin_logs (actor_id, created_at);

create index idx_admin_log_created
    on admin_logs (created_at);

create table admins
(
    created_at datetime(6)                      not null,
    id         bigint auto_increment
        primary key,
    updated_at datetime(6)                      not null,
    phone      varchar(13)                      not null,
    login_id   varchar(15)                      not null,
    name       varchar(20)                      not null,
    email      varchar(255)                     not null,
    password   varchar(255)                     not null,
    role       enum ('CS', 'OPERATOR', 'SUPER') not null,
    status     enum ('ACTIVE', 'INACTIVE')      not null,
    constraint UK3ctrm37nusjtpirk0wl0mmgw5
        unique (login_id)
);

create table brands
(
    created_at datetime(6) not null,
    deleted_at datetime(6) null,
    id         bigint auto_increment
        primary key,
    seller_id  bigint      not null,
    updated_at datetime(6) not null,
    name       varchar(50) not null,
    constraint UKb3xvnuppxuxc2sj6rwy7ohyoa
        unique (seller_id),
    constraint UKoce3937d2f4mpfqrycbr0l93m
        unique (name)
);

create table cart_items
(
    quantity         int         not null,
    cart_id          bigint      not null,
    created_at       datetime(6) not null,
    id               bigint auto_increment
        primary key,
    member_coupon_id bigint      null,
    product_id       bigint      not null,
    updated_at       datetime(6) not null,
    constraint uk_cart_items_cart_product
        unique (cart_id, product_id)
);

create table carts
(
    created_at  datetime(6) not null,
    customer_id bigint      not null,
    id          bigint auto_increment
        primary key,
    updated_at  datetime(6) not null,
    constraint UK88sv4i13lo80s74ox7rsb5a2c
        unique (customer_id)
);

create table categories
(
    depth      int         not null,
    sort_order int         not null,
    id         bigint auto_increment
        primary key,
    parent_id  bigint      null,
    parent_key bigint as (coalesce(`parent_id`, 0)) stored,
    name       varchar(50) not null,
    constraint uk_category_parent_key_name
        unique (parent_key, name)
);

create index idx_category_parent_id
    on categories (parent_id);

create table claim_items
(
    quantity      int         not null,
    claim_id      bigint      not null,
    created_at    datetime(6) not null,
    id            bigint auto_increment
        primary key,
    order_item_id bigint      not null,
    constraint uk_ci_claim_order_item
        unique (claim_id, order_item_id)
);

create index idx_ci_order_item_id
    on claim_items (order_item_id);

create table claims
(
    brand_id          bigint                                                                                           not null,
    completed_at      datetime(6)                                                                                      null,
    created_at        datetime(6)                                                                                      not null,
    customer_id       bigint                                                                                           not null,
    id                bigint auto_increment
        primary key,
    order_id          bigint                                                                                           not null,
    shipping_fee      bigint                                                                                           not null,
    updated_at        datetime(6)                                                                                      not null,
    claim_number      varchar(30)                                                                                      not null,
    reason            varchar(500)                                                                                     null,
    reject_reason     varchar(500)                                                                                     null,
    pickup_address    varchar(255)                                                                                     null,
    claim_reason_type enum ('CHANGE_OF_MIND', 'DEFECT', 'OTHER', 'WRONG_ITEM')                                         not null,
    claim_type        enum ('CANCEL', 'EXCHANGE', 'RETURN')                                                            not null,
    status            enum ('APPROVED', 'COMPLETED', 'INSPECTING', 'PICKING_UP', 'REJECTED', 'REQUESTED', 'WITHDRAWN') not null,
    constraint UK8prfn2h4t4bpdy5s6lonblk7m
        unique (claim_number)
);

create index idx_clm_brand_created
    on claims (brand_id, created_at);

create index idx_clm_customer_created
    on claims (customer_id, created_at);

create index idx_clm_order_id
    on claims (order_id);

create table conversations
(
    admin_id                      bigint        null,
    admin_last_read_message_id    bigint        null,
    closed_at                     datetime(6)   null,
    created_at                    datetime(6)   not null,
    customer_id                   bigint        not null,
    customer_last_read_message_id bigint        null,
    customer_left_at              datetime(6)   null,
    id                            bigint auto_increment
        primary key,
    last_message_created_at       datetime(6)   null,
    last_message_id               bigint        null,
    order_id                      bigint        null,
    inquiry_type                  varchar(20)   not null,
    status                        varchar(20)   not null,
    last_message_content          varchar(1000) null,
    check (`inquiry_type` in ('PRODUCT','DELIVERY','EXCHANGE','REFUND','PAYMENT','CUSTOMER','EVENT','REPORT','ETC')),
    check (`status` in ('WAITING','IN_PROGRESS','CLOSED'))
);

create table conversation_messages
(
    conversation_id   bigint        not null,
    created_at        datetime(6)   not null,
    id                bigint auto_increment
        primary key,
    sender_id         bigint        null,
    sender_type       varchar(20)   not null,
    client_message_id varchar(36)   null,
    content           varchar(1000) not null,
    constraint uk_conversation_messages_client_message
        unique (conversation_id, client_message_id),
    constraint FKcr8qqgnqnaqq2hw3gr4wtfe2a
        foreign key (conversation_id) references conversations (id),
    check (`sender_type` in ('CUSTOMER','ADMIN','SYSTEM'))
);

create index idx_conversation_messages_conversation
    on conversation_messages (conversation_id);

create index idx_conversations_admin_status_last_msg
    on conversations (admin_id, status, last_message_id);

create index idx_conversations_customer_last_msg
    on conversations (customer_id, last_message_id);

create index idx_conversations_status
    on conversations (status);

create table coupons
(
    discount_value      decimal(38, 2)              not null,
    issued_quantity     int                         not null,
    max_discount_amount decimal(38, 2)              null,
    min_order_amount    decimal(38, 2)              not null,
    stackable           bit                         not null,
    total_quantity      int                         not null,
    brand_id            bigint                      null,
    created_by_admin_id bigint                      null,
    id                  bigint auto_increment
        primary key,
    issue_end_at        datetime(6)                 not null,
    issue_start_at      datetime(6)                 not null,
    valid_end_at        datetime(6)                 not null,
    valid_start_at      datetime(6)                 not null,
    name                varchar(50)                 not null,
    discount_type       enum ('AMOUNT', 'RATE')     not null,
    issue_type          enum ('PLATFORM', 'SELLER') not null,
    status              enum ('ACTIVE', 'STOPPED')  not null
);

create table coupon_events
(
    coupon_id           bigint      not null,
    created_by_admin_id bigint      not null,
    id                  bigint auto_increment
        primary key,
    open_at             datetime(6) not null,
    name                varchar(50) not null,
    constraint UKlaprxrmgfkjf8lkvb78cukp34
        unique (coupon_id),
    constraint FKrokl5ek41xwjx3d9cnwmpg6v3
        foreign key (coupon_id) references coupons (id)
);

create index idx_coupon_issue_type_status
    on coupons (issue_type, status);

create table customer_coupons
(
    coupon_id   bigint                             not null,
    customer_id bigint                             not null,
    expires_at  datetime(6)                        not null,
    id          bigint auto_increment
        primary key,
    issued_at   datetime(6)                        not null,
    order_id    bigint                             null,
    used_at     datetime(6)                        null,
    status      enum ('EXPIRED', 'UNUSED', 'USED') not null,
    constraint uk_customer_coupon
        unique (customer_id, coupon_id),
    constraint FKc85sxaysivd1ufxu7a8q1oyki
        foreign key (coupon_id) references coupons (id)
);

create index idx_customer_coupon_status
    on customer_coupons (customer_id, status, expires_at);

create table customers
(
    created_at            datetime(6)                        not null,
    deleted_at            datetime(6)                        null,
    id                    bigint auto_increment
        primary key,
    total_purchase_amount bigint                             not null,
    updated_at            datetime(6)                        not null,
    nickname              varchar(10)                        not null,
    phone                 varchar(13)                        not null,
    login_id              varchar(15)                        not null,
    profile_image_url     varchar(500)                       null,
    address               varchar(255)                       null,
    email                 varchar(255)                       not null,
    password              varchar(255)                       not null,
    grade                 enum ('GOLD', 'SILVER', 'WELCOME') not null,
    status                enum ('ACTIVE', 'SUSPENDED')       not null,
    constraint UKa2b4dq08xcnfceldrq26nt0et
        unique (login_id),
    constraint UKrfbvkrffamfql7cjmen8v976v
        unique (email)
);

create table grades
(
    coupon_policy_id bigint                             null,
    id               bigint auto_increment
        primary key,
    min_amount       bigint                             not null,
    coupon_name      varchar(50)                        not null,
    name             enum ('GOLD', 'SILVER', 'WELCOME') not null,
    constraint UKiy0ymcq1if9inn1kptglyvqp
        unique (name)
);

create table order_items
(
    quantity                  int                                                                                            not null,
    brand_id                  bigint                                                                                         not null,
    confirmed_at              datetime(6)                                                                                    null,
    created_at                datetime(6)                                                                                    not null,
    delivered_at              datetime(6)                                                                                    null,
    id                        bigint auto_increment
        primary key,
    order_id                  bigint                                                                                         not null,
    platform_discount_amount  bigint                                                                                         not null,
    product_id                bigint                                                                                         not null,
    seller_customer_coupon_id bigint                                                                                         null,
    seller_discount_amount    bigint                                                                                         not null,
    unit_price                bigint                                                                                         not null,
    updated_at                datetime(6)                                                                                    not null,
    brand_name                varchar(255)                                                                                   not null,
    product_name              varchar(255)                                                                                   not null,
    thumbnail_url             varchar(255)                                                                                   null,
    status                    enum ('CANCELLED', 'CONFIRMED', 'DELIVERED', 'DELIVERING', 'ORDERED', 'PREPARING', 'RETURNED') not null
);

create index idx_oi_brand_id
    on order_items (brand_id);

create index idx_oi_order_id
    on order_items (order_id);

create index idx_oi_status_delivered
    on order_items (status, delivered_at);

create table orders
(
    created_at                     datetime(6)                                                not null,
    customer_id                    bigint                                                     not null,
    delivery_fee                   bigint                                                     not null,
    id                             bigint auto_increment
        primary key,
    platform_customer_coupon_id    bigint                                                     null,
    total_platform_discount_amount bigint                                                     not null,
    total_product_amount           bigint                                                     not null,
    total_seller_discount_amount   bigint                                                     not null,
    updated_at                     datetime(6)                                                not null,
    receiver_phone                 varchar(13)                                                not null,
    order_number                   varchar(30)                                                not null,
    idempotency_key                varchar(36)                                                not null,
    receiver_name                  varchar(50)                                                not null,
    request_hash                   varchar(64)                                                not null,
    delivery_address               varchar(255)                                               not null,
    delivery_request               varchar(255)                                               null,
    order_name                     varchar(255)                                               not null,
    thumbnail_url                  varchar(255)                                               null,
    status                         enum ('CANCELLED', 'COMPLETED', 'PAID', 'PENDING_PAYMENT') not null,
    constraint UKnthkiu7pgmnqnu86i2jyoe2v7
        unique (order_number),
    constraint uk_ord_customer_idempotency_key
        unique (customer_id, idempotency_key)
);

create index idx_ord_customer_created
    on orders (customer_id, created_at);

create index idx_ord_status_created
    on orders (status, created_at);

create table payments
(
    amount             bigint                                                               not null,
    cancelled_amount   bigint                                                               not null,
    created_at         datetime(6)                                                          not null,
    id                 bigint auto_increment
        primary key,
    order_id           bigint                                                               not null,
    paid_at            datetime(6)                                                          null,
    updated_at         datetime(6)                                                          not null,
    method             varchar(30)                                                          null,
    portone_payment_id varchar(100)                                                         not null,
    status             enum ('CANCELLED', 'FAILED', 'PAID', 'PARTIALLY_CANCELLED', 'READY') not null,
    constraint UK8vo36cen604as7etdfwmyjsxt
        unique (order_id),
    constraint UKlpdf8s7l4fxthqu7cfocp3aw
        unique (portone_payment_id)
);

create table product_likes
(
    customer_id bigint not null,
    id          bigint auto_increment
        primary key,
    product_id  bigint not null,
    constraint uk_product_like
        unique (customer_id, product_id)
);

create table product_review_histories
(
    admin_id      bigint                                   not null,
    id            bigint auto_increment
        primary key,
    product_id    bigint                                   not null,
    reviewed_at   datetime(6)                              not null,
    reject_reason varchar(255)                             null,
    result        enum ('APPROVED', 'PENDING', 'REJECTED') not null
);

create index idx_product_review_history_product_id
    on product_review_histories (product_id);

create table products
(
    content_version int                                      not null,
    like_count      int                                      not null,
    stock           int                                      not null,
    brand_id        bigint                                   not null,
    category_id     bigint                                   not null,
    deleted_at      datetime(6)                              null,
    id              bigint auto_increment
        primary key,
    price           bigint                                   not null,
    seller_id       bigint                                   not null,
    name            varchar(100)                             not null,
    description     text                                     null,
    reject_reason   varchar(255)                             null,
    thumbnail_url   varchar(255)                             null,
    status          enum ('APPROVED', 'PENDING', 'REJECTED') not null
);

create index idx_product_category_status
    on products (category_id, status);

create index idx_product_seller_id
    on products (seller_id);

create table purchase_histories
(
    amount      bigint      not null,
    claim_id    bigint      not null,
    created_at  datetime(6) not null,
    customer_id bigint      not null,
    id          bigint auto_increment
        primary key,
    order_id    bigint      not null,
    constraint uk_ph_order_claim
        unique (order_id, claim_id)
);

create table reviews
(
    rating        int           not null,
    created_at    datetime(6)   not null,
    deleted_at    datetime(6)   null,
    id            bigint auto_increment
        primary key,
    member_id     bigint        not null,
    order_item_id bigint        not null,
    product_id    bigint        not null,
    updated_at    datetime(6)   not null,
    content       varchar(1000) not null,
    constraint UK96f6ovfc9wn4579incehx4gra
        unique (order_item_id)
);

create table sellers
(
    approved_at      datetime(6)                                           null,
    id               bigint auto_increment
        primary key,
    business_number  varchar(20)                                           not null,
    owner_phone      varchar(20)                                           not null,
    login_id         varchar(30)                                           not null,
    owner_name       varchar(30)                                           not null,
    email            varchar(100)                                          not null,
    business_address varchar(255)                                          not null,
    password         varchar(255)                                          not null,
    reject_reason    varchar(255)                                          null,
    suspend_reason   varchar(255)                                          null,
    status           enum ('APPROVED', 'PENDING', 'REJECTED', 'SUSPENDED') not null,
    constraint UK411i31ri1c7c57j5v8q0hyp4d
        unique (email),
    constraint UKpq7hvhuspn6bscn3wd6i8etka
        unique (business_number),
    constraint UKq702ctbtsnohrbraajlt06cvb
        unique (login_id)
);

create table time_sales
(
    created_by_admin_id bigint      not null,
    end_at              datetime(6) not null,
    id                  bigint auto_increment
        primary key,
    start_at            datetime(6) not null,
    name                varchar(50) null
);

create table time_sale_products
(
    limit_quantity int    not null,
    sale_price     int    not null,
    sold_quantity  int    not null,
    id             bigint auto_increment
        primary key,
    product_id     bigint not null,
    time_sale_id   bigint not null,
    constraint uk_time_sale_product
        unique (time_sale_id, product_id),
    constraint FKdkupsa56ey75px7vhd2w6cp8r
        foreign key (time_sale_id) references time_sales (id)
);

create index idx_time_sale_start_end
    on time_sales (start_at, end_at);
