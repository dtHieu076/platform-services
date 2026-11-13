package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.agents.performance.evaluation.PerformanceEvaluationService;
import com.workflowplatform.core.selfhealing.api.dto.PerformanceEvaluationContracts.EvaluationResponse;
import com.workflowplatform.core.selfhealing.api.dto.PerformanceEvaluationContracts.MetricsDto;
import com.workflowplatform.core.shared.web.ApiResponse;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/selfhealing/performance")
@Profile("evaluation")
public class PerformanceEvaluationController {

  private final PerformanceEvaluationService evaluationService;

  @GetMapping("/evaluation")
  public ResponseEntity<ApiResponse<EvaluationResponse>> evaluate() {
    Map<String, PerformanceEvaluationService.EvaluationMetrics> all =
        evaluationService.evaluateAll();
    EvaluationResponse response =
        new EvaluationResponse(
            toDto(all.get("production")),
            toDto(all.get("singleMetric")),
            toDto(all.get("flatCorrelation")));
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  private static MetricsDto toDto(PerformanceEvaluationService.EvaluationMetrics m) {
    if (m == null) {
      return new MetricsDto(0, 0, 0, 0, 0, 0, 0);
    }
    return new MetricsDto(
        m.precision(),
        m.recall(),
        m.leadTimeMinutes(),
        m.falsePositiveRate(),
        m.diagnosisAccuracy(),
        m.silenceCorrectness(),
        m.sampleCount());
  }
}
