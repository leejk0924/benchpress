# seed

더미 데이터 생성기. 시드를 고정한 CSV를 생성하고 `LOAD DATA INFILE`로 적재한다.

```bash
make up      # Flyway 가 테이블을 먼저 만들어야 한다
make seed    # CSV 생성(infra/seed/data/) + 적재
make reset   # 부하테스트 전: 쿠폰 발급 기록·재고만 초기화
```

| 데이터 | 기본 규모 |
|---|---|
| 회원 | 1,000,000 |
| 상품 | 100,000 |
| 쿠폰 이벤트 | 30 (1번은 재고 100, k6 기본 대상) |
