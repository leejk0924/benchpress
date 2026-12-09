package com.benchpress.ops;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import tools.jackson.databind.JsonNode;

/**
 * load/run.sh 가 보낸 실행 기록 ({"meta": meta.json, "summary": k6 --summary-export, "k6ExitCode": N}).
 * 외부 입력은 여기서 한 번만 해석하고, 형식이 틀리면 IllegalArgumentException 을 던진다.
 *
 * @param throughput          http_reqs.rate (워밍업을 포함한 전체 실행 시간 기준 req/s)
 * @param p95Ms               http_req_duration{phase:main} 의 p(95), 없으면 http_req_duration 의 p(95)
 * @param integrityViolations integrity_violations 카운터 (정합성 검사가 없는 시나리오는 null)
 */
public record RunReport(String runId, String scenario, String variant, String env, String commit,
                        LocalDateTime startedAt, int k6ExitCode,
                        Double throughput, Double p95Ms, Long integrityViolations,
                        String metaJson, String summaryJson) {

    public static RunReport parse(JsonNode body) {
        JsonNode meta = body.path("meta");
        JsonNode summary = body.path("summary");
        if (!meta.isObject() || !summary.isObject()) {
            throw new IllegalArgumentException("meta 와 summary 객체가 필요합니다");
        }
        JsonNode k6ExitCode = body.path("k6ExitCode");
        if (!k6ExitCode.isInt()) {
            throw new IllegalArgumentException("k6ExitCode 정수가 필요합니다");
        }
        JsonNode metrics = summary.path("metrics");
        JsonNode duration = metrics.has("http_req_duration{phase:main}")
                ? metrics.path("http_req_duration{phase:main}")
                : metrics.path("http_req_duration");
        JsonNode violations = metrics.path("integrity_violations").path("count");
        return new RunReport(
                maxLength(requiredText(meta, "runId"), "runId", 200),
                maxLength(requiredText(meta, "scenario"), "scenario", 100),
                maxLength(requiredText(meta, "variant"), "variant", 100),
                maxLength(requiredText(meta, "env"), "env", 50),
                meta.path("commit").isString() ? maxLength(meta.path("commit").stringValue(), "commit", 64) : null,
                parseUtc(requiredText(meta, "startedAt")),
                k6ExitCode.intValue(),
                number(metrics.path("http_reqs").path("rate")),
                number(duration.path("p(95)")),
                violations.isNumber() ? violations.longValue() : null,
                meta.toString(),
                summary.toString());
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (!value.isString() || value.stringValue().isBlank()) {
            throw new IllegalArgumentException("meta." + field + " 값이 필요합니다");
        }
        return value.stringValue();
    }

    // 최대 길이는 V4__ops_load_run.sql 의 컬럼 길이와 같아야 한다
    private static String maxLength(String value, String field, int max) {
        if (value.length() > max) {
            throw new IllegalArgumentException("meta." + field + " 은 " + max + "자 이하여야 합니다");
        }
        return value;
    }

    private static Double number(JsonNode value) {
        return value.isNumber() ? value.doubleValue() : null;
    }

    private static LocalDateTime parseUtc(String value) {
        try {
            return LocalDateTime.ofInstant(Instant.parse(value), ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("meta.startedAt 은 ISO-8601 UTC 시각이어야 합니다: " + value);
        }
    }
}
