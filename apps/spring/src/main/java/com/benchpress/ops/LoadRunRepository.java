package com.benchpress.ops;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoadRunRepository extends JpaRepository<LoadRun, Long> {

    Optional<LoadRun> findByRunId(String runId);

    List<LoadRunSummary> findTop100ByOrderByIdDesc();
}
