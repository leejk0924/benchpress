# 사용 예
#   make up                 # Mac 단독으로 대상 스택 실행
#   make up ENV=pi          # (Pi에서) 대상 스택 실행
#   make monitoring-up      # (Mac) Prometheus + Grafana
#   make load SCENARIO=smoke
ENV ?= local
SCENARIO ?= smoke
VARIANT ?= none

COMPOSE = docker compose --env-file .env -f infra/compose.yml -f infra/compose.$(ENV).yml
MONITORING = ENV=$(ENV) docker compose --env-file .env -f infra/monitoring/compose.yml

.PHONY: up down logs monitoring-up monitoring-down load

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

load:
	ENV=$(ENV) ./load/run.sh $(SCENARIO) $(VARIANT)
