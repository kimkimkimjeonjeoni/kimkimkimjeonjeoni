-- 구매 실적을 클레임 단위에서 주문 상품 단위로 기록 (주문 상품당 한 건)
ALTER TABLE purchase_histories
    DROP INDEX uk_ph_order_claim,
    DROP COLUMN claim_id,
    ADD COLUMN order_item_id bigint NOT NULL,
    ADD CONSTRAINT uk_ph_order_item UNIQUE (order_item_id);
