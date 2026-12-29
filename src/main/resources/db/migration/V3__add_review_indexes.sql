-- 상품별 리뷰 최신순 조회
create index idx_reviews_product_deleted_created
    on reviews (product_id, deleted_at, created_at);

-- 내 리뷰 최신순 조회
create index idx_reviews_member_deleted_created
    on reviews (member_id, deleted_at, created_at);
