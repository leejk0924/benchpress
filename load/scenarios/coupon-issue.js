// 선착순 쿠폰 발급: 서로 다른 회원이 동시에 같은 이벤트에 몰린다
// 사용: make reset && make load SCENARIO=coupon-issue VARIANT=v1-naive
import http from 'k6/http';
import exec from 'k6/execution';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const VARIANT = __ENV.VARIANT || 'v1-naive';
const EVENT_ID = Number(__ENV.EVENT_ID || 1);

const integrityViolations = new Counter('integrity_violations');
const issued = new Counter('coupon_issued');
const rejected = new Counter('coupon_rejected');

export const options = {
  scenarios: {
    // JVM 워밍업: 상품 조회로 30초 데운다 (집계는 phase:main 태그로 분리)
    warmup: {
      executor: 'constant-vus',
      vus: 20,
      duration: '30s',
      exec: 'warmup',
      tags: { phase: 'warmup' },
    },
    main: {
      executor: 'shared-iterations',
      vus: Number(__ENV.VUS || 200),
      iterations: Number(__ENV.ITERATIONS || 5000),
      startTime: '30s',
      maxDuration: '2m',
      exec: 'issue',
      tags: { phase: 'main' },
    },
  },
  thresholds: {
    'http_req_duration{phase:main}': ['p(95)<1000'],
    'http_req_failed{phase:main}': ['rate<0.01'],
    integrity_violations: ['count==0'],
  },
};

export function warmup() {
  http.get(`${BASE_URL}/api/products/${1 + Math.floor(Math.random() * 1000)}`);
}

export function issue() {
  // 반복마다 서로 다른 회원
  const memberId = exec.scenario.iterationInTest + 1;
  const res = http.post(
    `${BASE_URL}/api/${VARIANT}/coupon-events/${EVENT_ID}/issue`,
    JSON.stringify({ memberId }),
    {
      headers: { 'Content-Type': 'application/json' },
      // 201(발급)과 409(소진/중복)은 정상 응답으로 본다. 발급 요청에만 적용한다.
      responseCallback: http.expectedStatuses(201, 409),
    },
  );
  check(res, { '201 or 409': (r) => r.status === 201 || r.status === 409 });
  if (res.status === 201) issued.add(1);
  if (res.status === 409) rejected.add(1);
}

// 정합성 검사: 초과 발급·중복 발급·재고 컬럼 불일치
export function teardown() {
  const stats = http.get(`${BASE_URL}/api/coupon-events/${EVENT_ID}/stats`).json();
  const overIssued = Math.max(0, stats.issuedRows - stats.totalQuantity);
  const lostUpdates = stats.issuedRows - stats.issuedQuantity;
  console.log(`[정합성] 재고=${stats.totalQuantity} 실제발급=${stats.issuedRows} 재고컬럼=${stats.issuedQuantity} ` +
    `초과발급=${overIssued} 중복발급=${stats.duplicateIssues} 갱신손실=${lostUpdates}`);
  // 잘못 발급된 쿠폰 수 (갱신 손실은 로그로만 확인)
  integrityViolations.add(overIssued + stats.duplicateIssues);
}
