#!/usr/bin/env bash
# 부하테스트 실행 래퍼 (Mac에서 실행)
#  - 전역 락: 한 번에 하나만 실행
#  - results/<run-id>/ 에 k6 요약과 메타데이터 저장
# 사용: load/run.sh <시나리오이름> [variant]
#   예) ENV=pi BASE_URL=http://benchpress-pi.local:8080 load/run.sh smoke
set -euo pipefail

SCENARIO="${1:?시나리오 이름이 필요합니다 (load/scenarios/<이름>.js)}"
VARIANT="${2:-none}"
ENV="${ENV:-local}"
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
  "startedAt": "$(date -u +%Y-%m-%dT%H:%M:%SZ)"
}
JSON

k6 run --summary-export "$OUT/summary.json" -e VARIANT="$VARIANT" "$ROOT/load/scenarios/$SCENARIO.js"
echo "결과: $OUT"
