-- 등급 정책 기본값. 이미 있는 등급(로컬에서 만든 것 등)은 건너뛴다.
insert ignore into grades (name, min_amount, coupon_name)
values ('WELCOME', 0, '5% 쿠폰'),
       ('SILVER', 1000000, '10% 쿠폰'),
       ('GOLD', 2000000, '20% 쿠폰');
