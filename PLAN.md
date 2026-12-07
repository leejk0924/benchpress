# benchpress 계획

학습용 프로젝트. 부하테스트와 모니터링으로 병목을 찾고, 개선하는 과정을 연구 블로그에 기록한다.
실서비스가 아니며 더미 데이터를 사용한다. 기능을 계속 덧붙여(append) 키워 나간다.

## 저장소 구조

public 모노레포. 비밀값은 `.env`(커밋 금지, `.env.example`만 커밋)와 GitHub Secrets로 관리한다.

```
apps/spring/   Java 25 · Spring Boot · Gradle KTS · Spring Data JPA · Flyway · Spring Security
               └ /admin 관리자 콘솔 (Thymeleaf) — 기능 체험, 실행 기록 조회
apps/node/     NestJS (Spring 이후)
apps/rust/     axum (Spring 이후)
load/          k6 시나리오, 실행 스크립트 (+ 카오스: Toxiproxy · Pumba, 2단계 이후)
infra/         compose (공통 + local / pi 덮어쓰기), 모니터링 설정, seed/, aws/ (Terraform)
blog/          Astro 정적 연구 블로그 → GitHub Pages (https://leejk0924.github.io/benchpress/)
```

## 공통 원칙

- **언어 간 계약 공유**: 모든 언어 구현이 같은 API 계약(OpenAPI)과 같은 DB 스키마를 따른다. Spring을 먼저 구현하고, Node/Rust는 고른 시나리오만 따라 구현한다.
- **variant 유지**: 개선 전 구현을 지우지 않고 variant로 남긴다. URL 경로로 구분한다 (`/api/{variant}/...`).
- **스키마**: 도메인 단위로 나눈다 (`member`, `product`, `coupon`, 실행 기록용 `ops` / 이후 `feed` …). 스키마 간 FK는 두지 않는다. variant별 인덱스를 어떻게 둘지(여러 인덱스를 함께 두고 힌트로 고를지, up/down DDL로 바꿀지)는 기능을 구현할 때 정한다.
  - 주의: 인덱스를 함께 두면 쓰기 성능이 떨어져 쓰기 위주 실험의 수치가 오염될 수 있다.
- **더미 데이터**: 시드를 고정한 CSV를 생성하고 `LOAD DATA INFILE`로 적재한다 (`infra/seed/`). 보관/삭제는 남은 디스크 용량을 보고 그때그때 판단한다.
- **실행**: 부하테스트는 Mac에서 k6로 직접 실행한다. 전역 락을 걸어 한 번에 하나만 실행한다.
- **재현성**: 컨테이너 리소스 제한을 고정하고, 앞 30초 워밍업은 집계에서 뺀다. 실행마다 메타데이터(커밋 해시, variant, 데이터셋 버전, 리소스 제한, 측정 환경, Pi 온도/클럭)를 기록한다.
- **결과**: `results/`에 로컬로 저장한다 (gitignore). 관리자 콘솔에서 실행 기록을 조회한다. 블로그 글은 결과를 직접 보고 작성한다 (자동 연동 없음).
- **정합성 검사**: 테스트가 끝나면 비즈니스 규칙 위반을 자동으로 검사한다 (예: 초과 발급, 중복 발급).

> 구현할 때 정할 것: k6 실행 기록을 관리자 콘솔로 보내는 방법 (예: 실행 스크립트가 끝난 뒤 summary.json을 콘솔 API로 POST).

## 측정 환경

| 프로필 | 용도 | 구성 |
|---|---|---|
| `local` | 간단한 확인 | Mac 하나로 전부 실행. Docker Desktop 할당 16GB / 8 CPU 필요 |
| `pi` | 본격 평가 (블로그 기본 측정 환경) | Pi 5 8GB: 앱 ×2 + nginx + MySQL + Redis + exporter(node, cAdvisor, mysqld, redis)<br>Mac: k6 + Prometheus + Grafana |
| `aws` | 나중에 (Terraform 코드만 작성해 둠) | 서버용 EC2 1대 + k6용 EC2 1대 (같은 AZ), 월 $20 Budgets 알림, user-data로 3시간 뒤 자동 종료, 끝나면 `terraform destroy` |

- Pi 조건: SSD(USB 또는 NVMe — SD카드 금지), Mac과 유선 이더넷 연결, 액티브 쿨러.
- 로컬(Mac 단독) 측정은 k6와 서버가 CPU를 나눠 쓰므로 절대 수치보다 **같은 조건에서의 variant 간 상대 비교**로만 해석한다.

## 모니터링

Prometheus + Grafana로 시작한다 (Micrometer / prom-client / Rust metrics, mysqld/redis exporter, cAdvisor).
로그(Loki)와 트레이싱(Tempo / OpenTelemetry)은 병목 추적 단계에서 추가한다.

## 블로그

- Astro + MDX. GitHub Actions로 `blog/`만 빌드해서 Pages에 배포한다 (`base: '/benchpress'`).
- 글 유형
  - **실험**: 가설 → 측정 환경 → 개선 전 결과 → 원인 분석 → 개선 → 개선 후 결과 → 배운 점
  - **개발기**: 구현 과정, 캡처, 겪은 문제를 자유롭게 기록
- 도메인과 언어는 태그로 붙인다.
- 페이지 구성: 홈(성장 타임라인) / 도메인별 / 아키텍처 / 언어 비교

## 로드맵

### 마일스톤 1 — 상품 조회 + 선착순 쿠폰 발급 (Spring)

```
GET  /api/products?page=&size=
GET  /api/products/{id}
POST /api/{variant}/coupon-events/{eventId}/issue    body: { memberId }
GET  /api/coupon-events/{eventId}/stats              (정합성 검사용)
```

규칙: 회원 1명당 이벤트 1회만 발급하고, 재고를 넘겨 발급하지 않는다.
데이터: 회원 100만, 상품 10만, 쿠폰 이벤트 수십 개.

| 순서 | variant | 방식 | 배우는 것 |
|---|---|---|---|
| 1 | v1-naive | 조회 → 확인 → 저장 | 경쟁 조건으로 인한 초과 발급 |
| 2 | v3-pessimistic | `SELECT … FOR UPDATE` | 락 경합, 커넥션 풀 고갈 |
| 3 | v5-redis | Redis `DECR` / Lua + DB 비동기 저장 | 처리량 증가, Redis와 DB 간 정합성 |
| 4 | v2-synchronized | Java `synchronized` | 앱 2대(replicas + nginx)로 늘리면 깨짐 |
| 5 | v4-optimistic | `@Version` + 재시도 | 경합이 심할수록 재시도 폭증 |

### 이후 (순서 미정)

- 카오스 테스트 (Toxiproxy, Pumba, 필요 시 Chaos Monkey for Spring Boot)
- 커머스 확장: 검색, 주문/결제, 주문 알림, 판매 통계 대시보드, 대기열
- SNS 피드 도메인
- Node(NestJS) / Rust(axum) 구현과 언어 비교
- 로그·트레이싱 도입
- AWS 측정 (EC2 → RDS / ElastiCache / ALB + ASG / ECS)
