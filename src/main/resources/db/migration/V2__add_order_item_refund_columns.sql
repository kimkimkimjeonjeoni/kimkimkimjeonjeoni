-- 주문 상품 부분 환불: 환불된 수량과 금액 (기존 주문은 0)
alter table order_items
    add column refunded_quantity int    not null default 0,
    add column refunded_amount   bigint not null default 0;
