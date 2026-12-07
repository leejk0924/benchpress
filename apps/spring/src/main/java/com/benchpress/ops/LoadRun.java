package com.benchpress.ops;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(catalog = "ops", name = "load_run")
public class LoadRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String runId;
    private String scenario;
    private String variant;
    private String env;
    private String commitHash;
    private LocalDateTime startedAt;
    private int k6ExitCode;
    private Double throughput;
    private Double p95Ms;
    private Long integrityViolations;
    @JdbcTypeCode(SqlTypes.JSON)
    private String meta;
    @JdbcTypeCode(SqlTypes.JSON)
    private String summary;
    private LocalDateTime createdAt;

    protected LoadRun() {
    }

    public LoadRun(RunReport report) {
        this.runId = report.runId();
        this.scenario = report.scenario();
        this.variant = report.variant();
        this.env = report.env();
        this.commitHash = report.commit();
        this.startedAt = report.startedAt();
        this.k6ExitCode = report.k6ExitCode();
        this.throughput = report.throughput();
        this.p95Ms = report.p95Ms();
        this.integrityViolations = report.integrityViolations();
        this.meta = report.metaJson();
        this.summary = report.summaryJson();
        this.createdAt = LocalDateTime.now();
    }

    public String getIntegrityResult() {
        if (integrityViolations == null) {
            return "검사 없음";
        }
        return integrityViolations == 0 ? "통과" : "위반 " + integrityViolations + "건";
    }

    public Long getId() { return id; }
    public String getRunId() { return runId; }
    public String getScenario() { return scenario; }
    public String getVariant() { return variant; }
    public String getEnv() { return env; }
    public String getCommitHash() { return commitHash; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public int getK6ExitCode() { return k6ExitCode; }
    public Double getThroughput() { return throughput; }
    public Double getP95Ms() { return p95Ms; }
    public Long getIntegrityViolations() { return integrityViolations; }
}
