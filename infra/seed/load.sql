-- 시드 CSV 적재 (root 로 실행). 기존 데이터를 비우고 다시 넣는다.
SET SESSION foreign_key_checks = 0;
SET SESSION unique_checks = 0;

TRUNCATE member.member;
LOAD DATA INFILE '/var/lib/mysql-files/seed/members.csv' INTO TABLE member.member
    FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' LINES TERMINATED BY '\r\n'
    (id, email, name, created_at);

TRUNCATE product.product;
LOAD DATA INFILE '/var/lib/mysql-files/seed/products.csv' INTO TABLE product.product
    FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' LINES TERMINATED BY '\r\n'
    (id, name, category, price, created_at);

TRUNCATE coupon.coupon_issue;
TRUNCATE coupon.coupon_event;
LOAD DATA INFILE '/var/lib/mysql-files/seed/coupon_events.csv' INTO TABLE coupon.coupon_event
    FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' LINES TERMINATED BY '\r\n'
    (id, name, total_quantity, issued_quantity, created_at);

SELECT 'member' AS tbl, COUNT(*) AS cnt FROM member.member
UNION ALL SELECT 'product', COUNT(*) FROM product.product
UNION ALL SELECT 'coupon_event', COUNT(*) FROM coupon.coupon_event;
