package com.workflowplatform.core.selfhealing.api.dto;

public final class PerformanceEvaluationContracts {

  private PerformanceEvaluationContracts() {}

  public record MetricsDto(
      double precision,
      double recall,
      double leadTimeMinutes,
      double falsePositiveRate,
      double diagnosisAccuracy,
      double silenceCorrectness,
      int sampleCount) {}

  public record EvaluationResponse(
      MetricsDto production, MetricsDto singleMetric, MetricsDto flatCorrelation) {}
}
