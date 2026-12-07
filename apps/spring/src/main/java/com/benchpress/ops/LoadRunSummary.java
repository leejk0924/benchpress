package com.benchpress.ops;

import java.time.LocalDateTime;

/** 실행 기록 목록용 projection: 지표 컬럼만 읽고 meta/summary JSON 은 읽지 않는다 */
public interface LoadRunSummary {

    Long getId();
    String getScenario();
    String getVariant();
    String getEnv();
    String getCommitHash();
    LocalDateTime getStartedAt();
    int getK6ExitCode();
    Double getThroughput();
    Double getP95Ms();
    Long getIntegrityViolations();

    default String getIntegrityResult() {
        return integrityResult(getIntegrityViolations());
    }

    static String integrityResult(Long violations) {
        if (violations == null) {
            return "검사 없음";
        }
        return violations == 0 ? "통과" : "위반 " + violations + "건";
    }
}
