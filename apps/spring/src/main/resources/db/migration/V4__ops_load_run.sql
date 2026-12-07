-- 부하테스트 실행 기록. 비교에 쓰는 지표는 컬럼으로 뽑고, 원본(meta/summary)은 JSON 으로 그대로 둔다.
CREATE TABLE ops.load_run (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    run_id                VARCHAR(200) NOT NULL,
    scenario              VARCHAR(100) NOT NULL,
    variant               VARCHAR(100) NOT NULL,
    env                   VARCHAR(50)  NOT NULL,
    commit_hash           VARCHAR(64),
    started_at            DATETIME(6)  NOT NULL,
    k6_exit_code          INT          NOT NULL,
    throughput            DOUBLE,
    p95_ms                DOUBLE,
    integrity_violations  BIGINT,
    meta                  JSON         NOT NULL,
    summary               JSON         NOT NULL,
    created_at            DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_load_run_run_id (run_id)
);
