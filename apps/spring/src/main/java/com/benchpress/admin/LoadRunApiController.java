package com.benchpress.admin;

import com.benchpress.ops.LoadRun;
import com.benchpress.ops.LoadRunRepository;
import com.benchpress.ops.RunReport;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/** load/run.sh 가 실행 기록을 보내는 API (HTTP Basic, SecurityConfig 참고) */
@RestController
public class LoadRunApiController {

    private final LoadRunRepository repository;

    public LoadRunApiController(LoadRunRepository repository) {
        this.repository = repository;
    }

    /** 같은 runId 를 다시 보내면 저장하지 않고 기존 기록을 돌려준다 (재전송해도 결과가 같다) */
    @PostMapping(path = "/admin/api/runs", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Long>> record(@RequestBody JsonNode body) {
        RunReport report = RunReport.parse(body);
        var existing = repository.findByRunId(report.runId());
        if (existing.isPresent()) {
            return ResponseEntity.ok(Map.of("id", existing.get().getId()));
        }
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(Map.of("id", repository.save(new LoadRun(report)).getId()));
        } catch (DataIntegrityViolationException e) {
            // 같은 runId 가 동시에 들어와 다른 요청이 먼저 저장한 경우: 그 기록을 돌려준다
            LoadRun saved = repository.findByRunId(report.runId()).orElseThrow(() -> e);
            return ResponseEntity.ok(Map.of("id", saved.getId()));
        }
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handle(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }
}
