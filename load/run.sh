#!/usr/bin/env bash
# 부하테스트 실행 래퍼 (Mac에서 실행)
#  - 전역 락: 한 번에 하나만 실행
#  - results/<run-id>/ 에 k6 요약과 메타데이터 저장
#  - 끝나면 관리자 콘솔(BASE_URL/admin/api/runs)로 실행 기록 전송 (실패해도 결과 파일은 남는다)
#    자격 증명: ADMIN_USERNAME/ADMIN_PASSWORD 환경 변수, 없으면 .env 값 (대상 장비의 .env 와 같아야 한다)
# 사용: load/run.sh <시나리오이름> [variant]
#   예) ENV=pi BASE_URL=http://benchpress-pi.local:8080 load/run.sh smoke
set -euo pipefail

SCENARIO="${1:?시나리오 이름이 필요합니다 (load/scenarios/<이름>.js)}"
VARIANT="${2:-none}"
ENV="${ENV:-local}"
BASE_URL="${BASE_URL:-http://localhost:8080}"
export BASE_URL
# meta.json 을 문자열 그대로 만들므로 JSON 을 깨뜨릴 수 있는 문자는 받지 않는다
# SCENARIO·VARIANT·ENV 는 파일 경로에도 쓰이므로 / 와 .. 를 받지 않는다
SAFE_NAME='^[A-Za-z0-9._-]+$'
for name in SCENARIO VARIANT ENV; do
  if [[ ! "${!name}" =~ $SAFE_NAME || "${!name}" == *..* ]]; then
    echo "$name 에는 영문·숫자와 . _ - 만 쓸 수 있고 .. 는 쓸 수 없습니다: ${!name}" >&2
    exit 1
  fi
done
SAFE_URL='^[A-Za-z0-9._:/-]+$'
if [[ ! "$BASE_URL" =~ $SAFE_URL ]]; then
  echo "BASE_URL 에는 영문·숫자와 . _ : / - 만 쓸 수 있습니다: $BASE_URL" >&2
  exit 1
fi
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
LOCK_DIR="$ROOT/results/.lock"

mkdir -p "$ROOT/results"
if ! mkdir "$LOCK_DIR" 2>/dev/null; then
  echo "다른 부하테스트가 실행 중입니다 ($LOCK_DIR). 끝난 뒤 다시 실행하세요." >&2
  exit 1
fi
trap 'rmdir "$LOCK_DIR"' EXIT

RUN_ID="$(date +%Y%m%d-%H%M%S)-$SCENARIO-$VARIANT"
OUT="$ROOT/results/$RUN_ID"
mkdir -p "$OUT"

cat > "$OUT/meta.json" <<JSON
{
  "runId": "$RUN_ID",
  "scenario": "$SCENARIO",
  "variant": "$VARIANT",
  "env": "$ENV",
  "commit": "$(git -C "$ROOT" rev-parse --short HEAD 2>/dev/null || echo none)",
  "baseUrl": "$BASE_URL",
  "startedAt": "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
}
JSON

env_value() {
  [[ -f "$ROOT/.env" ]] && sed -n "s/^$1=//p" "$ROOT/.env" | tail -n 1
}

send_run() {
  local user="${ADMIN_USERNAME:-$(env_value ADMIN_USERNAME)}"
  local pass="${ADMIN_PASSWORD:-$(env_value ADMIN_PASSWORD)}"
  if [[ ! -s "$OUT/summary.json" ]]; then
    echo "경고: summary.json 이 없어 실행 기록을 보내지 않았습니다." >&2
    return
  fi
  if [[ -z "$user" || -z "$pass" ]]; then
    echo "경고: ADMIN_USERNAME/ADMIN_PASSWORD 가 없어 실행 기록을 보내지 않았습니다." >&2
    return
  fi
  if ! printf '{"meta": %s, "summary": %s, "k6ExitCode": %d}' \
      "$(cat "$OUT/meta.json")" "$(cat "$OUT/summary.json")" "$1" |
      curl -sS -f --max-time 10 -u "$user:$pass" -H 'Content-Type: application/json' \
        --data-binary @- -o /dev/null "$BASE_URL/admin/api/runs"; then
    echo "경고: 실행 기록을 $BASE_URL 로 보내지 못했습니다. 결과 파일은 남아 있습니다." >&2
    return
  fi
  echo "실행 기록 전송: $BASE_URL/admin/runs"
}

# 임계치 실패(종료 코드 ≠ 0)여도 기록은 보내고, 원래 종료 코드로 끝낸다
K6_EXIT=0
k6 run --summary-export "$OUT/summary.json" -e VARIANT="$VARIANT" "$ROOT/load/scenarios/$SCENARIO.js" || K6_EXIT=$?
echo "결과: $OUT"
send_run "$K6_EXIT"
exit "$K6_EXIT"
