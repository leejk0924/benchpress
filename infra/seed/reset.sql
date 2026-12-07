-- 부하테스트 전 초기화: 테스트가 바꾸는 데이터만 되돌린다
TRUNCATE coupon.coupon_issue;
UPDATE coupon.coupon_event SET issued_quantity = 0;
