#!/usr/bin/env python3
"""더미 데이터 CSV 생성기. 시드가 고정되어 있어 매번 같은 데이터를 만든다.

사용: python3 infra/seed/generate.py [--members N] [--products N] [--events N]
결과: infra/seed/data/*.csv  (git 제외)
"""
import argparse
import csv
import random
from datetime import datetime, timedelta
from pathlib import Path

SEED = 20261207
OUT = Path(__file__).parent / "data"
BASE_TIME = datetime(2026, 1, 1)
CATEGORIES = ["패션", "뷰티", "식품", "가전", "도서", "스포츠", "리빙", "완구", "티켓", "여행"]


def ts(rng: random.Random) -> str:
    return (BASE_TIME + timedelta(seconds=rng.randrange(300 * 24 * 3600))).strftime("%Y-%m-%d %H:%M:%S")


def write(name: str, rows) -> None:
    path = OUT / f"{name}.csv"
    with path.open("w", newline="", encoding="utf-8") as f:
        csv.writer(f).writerows(rows)
    print(f"{path} 생성")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--members", type=int, default=1_000_000)
    parser.add_argument("--products", type=int, default=100_000)
    parser.add_argument("--events", type=int, default=30)
    args = parser.parse_args()

    rng = random.Random(SEED)
    OUT.mkdir(exist_ok=True)

    write("members", ((i, f"user{i}@example.com", f"회원{i}", ts(rng)) for i in range(1, args.members + 1)))
    write("products", (
        (i, f"상품{i}", rng.choice(CATEGORIES), rng.randrange(1_000, 500_000, 100), ts(rng))
        for i in range(1, args.products + 1)
    ))
    # 이벤트 1번은 k6 기본 시나리오용 (재고 100)
    write("coupon_events", (
        (i, f"선착순 쿠폰 {i}", 100 if i == 1 else rng.choice([100, 1_000, 10_000]), 0, ts(rng))
        for i in range(1, args.events + 1)
    ))


if __name__ == "__main__":
    main()
