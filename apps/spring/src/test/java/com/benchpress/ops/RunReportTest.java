package com.benchpress.ops;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

public class RunReportTest {

    public static final String META = """
            {"runId": "20261207-120000-coupon-issue-v1-naive", "scenario": "coupon-issue", "variant": "v1-naive",
             "env": "pi", "commit": "abc1234", "startedAt": "2026-12-07T03:00:00Z", "baseUrl": "http://pi:8080"}""";

    // k6 --summary-export 형식에서 필요한 부분만 남긴 예
    public static final String SUMMARY = """
            {"root_group": {"name": "", "groups": {}, "checks": {}},
             "metrics": {
               "http_reqs": {"count": 5600, "rate": 62.25},
               "http_req_duration": {"avg": 10.1, "min": 1.0, "med": 5.0, "max": 900.0, "p(90)": 20.0, "p(95)": 40.0},
               "http_req_duration{phase:main}": {"avg": 50.0, "min": 2.0, "med": 30.0, "max": 900.0,
                                                 "p(90)": 120.0, "p(95)": 180.5, "thresholds": {"p(95)<1000": false}},
               "integrity_violations": {"count": 37, "rate": 0.41, "thresholds": {"count==0": true}}
             }}""";

    final JsonMapper mapper = JsonMapper.builder().build();

    RunReport parse(String meta, String summary, int k6ExitCode) {
        return RunReport.parse(mapper.readTree(
                "{\"meta\": " + meta + ", \"summary\": " + summary + ", \"k6ExitCode\": " + k6ExitCode + "}"));
    }

    @Test
    void 요약에서_처리량_main_구간_p95_정합성_위반_수를_뽑는다() {
        RunReport report = parse(META, SUMMARY, 99);

        assertThat(report.runId()).isEqualTo("20261207-120000-coupon-issue-v1-naive");
        assertThat(report.scenario()).isEqualTo("coupon-issue");
        assertThat(report.variant()).isEqualTo("v1-naive");
        assertThat(report.env()).isEqualTo("pi");
        assertThat(report.commit()).isEqualTo("abc1234");
        assertThat(report.startedAt()).isEqualTo(LocalDateTime.of(2026, 12, 7, 3, 0, 0));
        assertThat(report.k6ExitCode()).isEqualTo(99);
        assertThat(report.throughput()).isEqualTo(62.25);
        assertThat(report.p95Ms()).isEqualTo(180.5);
        assertThat(report.integrityViolations()).isEqualTo(37L);
        assertThat(report.metaJson()).contains("baseUrl");
    }

    @Test
    void main_구간과_정합성_지표가_없는_시나리오는_전체_p95와_null() {
        String smoke = """
                {"metrics": {"http_reqs": {"count": 100, "rate": 10.0},
                             "http_req_duration": {"avg": 3.0, "p(95)": 7.5}}}""";

        RunReport report = parse(META, smoke, 0);

        assertThat(report.p95Ms()).isEqualTo(7.5);
        assertThat(report.integrityViolations()).isNull();
    }

    @Test
    void 필수_메타가_빠지면_거부() {
        String noRunId = META.replace("\"runId\"", "\"other\"");

        assertThatThrownBy(() -> parse(noRunId, SUMMARY, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("runId");
    }

    @Test
    void 컬럼_길이를_넘는_메타는_거부() {
        String longRunId = META.replace("20261207-120000-coupon-issue-v1-naive", "r".repeat(201));
        String longCommit = META.replace("abc1234", "c".repeat(65));

        assertThat(parse(META.replace("20261207-120000-coupon-issue-v1-naive", "r".repeat(200)), SUMMARY, 0).runId())
                .hasSize(200);
        assertThatThrownBy(() -> parse(longRunId, SUMMARY, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("runId");
        assertThatThrownBy(() -> parse(longCommit, SUMMARY, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("commit");
    }

    @Test
    void 시작_시각_형식이_틀리면_거부() {
        String badTime = META.replace("2026-12-07T03:00:00Z", "어제");

        assertThatThrownBy(() -> parse(badTime, SUMMARY, 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
