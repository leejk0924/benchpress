#!/bin/bash
# 도메인별 스키마 생성 + 앱 계정에 스키마 단위 권한 부여 (최초 기동 시 1회)
# 테스트(Testcontainers)에서도 같은 스크립트를 사용한다
set -e
mysql -uroot -p"${MYSQL_ROOT_PASSWORD}" <<SQL
CREATE DATABASE IF NOT EXISTS member;
CREATE DATABASE IF NOT EXISTS product;
CREATE DATABASE IF NOT EXISTS coupon;
CREATE DATABASE IF NOT EXISTS ops;
GRANT ALL PRIVILEGES ON member.*  TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON product.* TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON coupon.*  TO '${MYSQL_USER}'@'%';
GRANT ALL PRIVILEGES ON ops.*     TO '${MYSQL_USER}'@'%';
SQL
