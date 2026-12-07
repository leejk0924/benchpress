CREATE TABLE coupon.coupon_event (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    name             VARCHAR(100) NOT NULL,
    total_quantity   INT          NOT NULL,
    issued_quantity  INT          NOT NULL DEFAULT 0,
    created_at       DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
);

-- (event_id, member_id) 에 UNIQUE 를 일부러 걸지 않는다.
-- DB 제약이 중복을 막아 버리면 애플리케이션 동시성 문제(v1-naive)가 드러나지 않기 때문이다.
-- 스키마가 다르므로 member/product 로의 FK 도 두지 않는다.
CREATE TABLE coupon.coupon_issue (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    event_id   BIGINT      NOT NULL,
    member_id  BIGINT      NOT NULL,
    issued_at  DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_coupon_issue_event_member (event_id, member_id)
);
