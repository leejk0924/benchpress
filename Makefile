# 사용 예
#   make up                 # Mac 단독으로 대상 스택 실행
#   make up ENV=pi          # (Pi에서) 대상 스택 실행
#   make monitoring-up      # (Mac) Prometheus + Grafana
#   make seed               # 더미 데이터 생성 + 적재
#   make reset              # 부하테스트 전 쿠폰 데이터 초기화
#   make load SCENARIO=coupon-issue VARIANT=v1-naive
ENV ?= local
SCENARIO ?= smoke
VARIANT ?= none

COMPOSE = docker compose --env-file .env -f infra/compose.yml -f infra/compose.$(ENV).yml
MONITORING = ENV=$(ENV) docker compose --env-file .env -f infra/monitoring/compose.yml

MYSQL_ROOT = $(COMPOSE) exec -T mysql sh -c 'mysql -uroot -p"$$MYSQL_ROOT_PASSWORD"'

.PHONY: up down logs monitoring-up monitoring-down seed reset load

up:
	$(COMPOSE) up -d --build

down:
	$(COMPOSE) down

logs:
	$(COMPOSE) logs -f app

monitoring-up:
	$(MONITORING) up -d

monitoring-down:
	$(MONITORING) down

seed:
	python3 infra/seed/generate.py
	$(MYSQL_ROOT) < infra/seed/load.sql

reset:
	$(MYSQL_ROOT) < infra/seed/reset.sql

load:
	ENV=$(ENV) ./load/run.sh $(SCENARIO) $(VARIANT)
