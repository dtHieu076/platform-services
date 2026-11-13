package com.workflowplatform.core.selfhealing.agents.performance.evaluation;

import com.workflowplatform.core.selfhealing.agents.performance.config.PerformanceWatchProperties;
import com.workflowplatform.core.selfhealing.agents.performance.correlation.CorrelationStrategy;
import com.workflowplatform.core.selfhealing.agents.performance.detector.PerformanceDetectorStrategy;
import com.workflowplatform.core.selfhealing.agents.performance.source.ChangeEventReader;
import com.workflowplatform.core.selfhealing.agents.performance.source.PerformanceSignalReader;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceGroundTruthEntity;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import com.workflowplatform.core.selfhealing.domain.performance.enums.DiagnosisType;
import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import com.workflowplatform.core.selfhealing.repository.PerformanceGroundTruthRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("evaluation")
public class PerformanceEvaluationService {

  private final PerformanceSignalReader signalReader;
  private final ChangeEventReader changeEventReader;
  private final PerformanceDetectorStrategy multiSignalDetector;
  private final PerformanceDetectorStrategy singleMetricDetector;
  private final CorrelationStrategy topologyCorrelation;
  private final CorrelationStrategy flatCorrelation;
  private final PerformanceGroundTruthRepository groundTruthRepository;
  private final PerformanceWatchProperties properties;

  public PerformanceEvaluationService(
      PerformanceSignalReader signalReader,
      ChangeEventReader changeEventReader,
      @Qualifier("multiSignalDetector") PerformanceDetectorStrategy multiSignalDetector,
      @Qualifier("singleMetricDetector") PerformanceDetectorStrategy singleMetricDetector,
      @Qualifier("topologyWeightedCorrelation") CorrelationStrategy topologyCorrelation,
      @Qualifier("flatCorrelation") CorrelationStrategy flatCorrelation,
      PerformanceGroundTruthRepository groundTruthRepository,
      PerformanceWatchProperties properties) {
    this.signalReader = signalReader;
    this.changeEventReader = changeEventReader;
    this.multiSignalDetector = multiSignalDetector;
    this.singleMetricDetector = singleMetricDetector;
    this.topologyCorrelation = topologyCorrelation;
    this.flatCorrelation = flatCorrelation;
    this.groundTruthRepository = groundTruthRepository;
    this.properties = properties;
  }

  public record EvaluationMetrics(
      double precision,
      double recall,
      double leadTimeMinutes,
      double falsePositiveRate,
      double diagnosisAccuracy,
      double silenceCorrectness,
      int sampleCount) {}

  public EvaluationMetrics evaluateProduction() {
    return evaluate(multiSignalDetector, topologyCorrelation);
  }

  public EvaluationMetrics evaluateSingleMetricBaseline() {
    return evaluate(singleMetricDetector, topologyCorrelation);
  }

  public EvaluationMetrics evaluateFlatCorrelationBaseline() {
    return evaluate(multiSignalDetector, flatCorrelation);
  }

  public Map<String, EvaluationMetrics> evaluateAll() {
    return Map.of(
        "production", evaluateProduction(),
        "singleMetric", evaluateSingleMetricBaseline(),
        "flatCorrelation", evaluateFlatCorrelationBaseline());
  }

  private EvaluationMetrics evaluate(
      PerformanceDetectorStrategy detector, CorrelationStrategy correlation) {
    List<PerformanceGroundTruthEntity> labels = groundTruthRepository.findAll();
    if (labels.isEmpty()) {
      return new EvaluationMetrics(0, 0, 0, 0, 0, 0, 0);
    }

    int truePositives = 0, falsePositives = 0, falseNegatives = 0;
    int diagnosisMatches = 0, diagnosisTotal = 0;
    int correctSilence = 0, expectedSilence = 0;
    long totalLeadTimeMinutes = 0;
    int leadTimeSamples = 0;

    for (PerformanceGroundTruthEntity label : labels) {
      Optional<PerformanceInsightEntity> insight = replay(label, detector, correlation);
      DiagnosisType expected = label.getExpectedDiagnosis();

      if (expected == DiagnosisType.UNKNOWN) {
        expectedSilence++;
        if (insight.isEmpty()) correctSilence++;
        else falsePositives++;
        continue;
      }

      if (insight.isEmpty()) {
        falseNegatives++;
        continue;
      }

      truePositives++;
      diagnosisTotal++;
      if (insight.get().getDiagnosisType() == expected) diagnosisMatches++;
      long lead =
          Duration.between(label.getTimeWindowStart(), insight.get().getCreatedAt()).toMinutes();
      totalLeadTimeMinutes += Math.max(0, lead);
      leadTimeSamples++;
    }

    return new EvaluationMetrics(
        divide(truePositives, truePositives + falsePositives),
        divide(truePositives, truePositives + falseNegatives),
        divide(totalLeadTimeMinutes, leadTimeSamples),
        divide(falsePositives, falsePositives + truePositives),
        divide(diagnosisMatches, diagnosisTotal),
        divide(correctSilence, expectedSilence),
        labels.size());
  }

  private Optional<PerformanceInsightEntity> replay(
      PerformanceGroundTruthEntity label,
      PerformanceDetectorStrategy detector,
      CorrelationStrategy correlation) {
    Instant windowStart = label.getTimeWindowStart();
    Instant windowEnd = label.getTimeWindowEnd();
    Instant baselineEnd = windowStart;
    Instant baselineStart = baselineEnd.minus(properties.getBaselineLookback());

    Map<SignalSnapshot.Signal, Double> current =
        signalReader.readCurrent(
            label.getProcessDefinitionId(),
            label.getElementId(),
            label.getJobType(),
            windowStart,
            windowEnd);
    Map<SignalSnapshot.Signal, Double> means =
        signalReader.readBaselineMean(
            label.getProcessDefinitionId(),
            label.getElementId(),
            label.getJobType(),
            baselineStart,
            baselineEnd);
    Map<SignalSnapshot.Signal, Double> stds =
        signalReader.readBaselineStd(
            label.getProcessDefinitionId(),
            label.getElementId(),
            label.getJobType(),
            baselineStart,
            baselineEnd);

    if (current.size() < 2 || means.isEmpty() || stds.isEmpty()) return Optional.empty();

    SignalSnapshot snapshot =
        detector.evaluate(
            current,
            means,
            stds,
            new EnumMap<>(properties.getSignalWeights()),
            windowStart,
            windowEnd);
    if (!snapshot.isCoherent()) return Optional.empty();

    Instant changePoint =
        windowStart.plusMillis(Duration.between(windowStart, windowEnd).toMillis() / 2);
    List<ChangeEventReader.ChangeEventView> candidates =
        changeEventReader.readForElement(
            label.getEnvironmentId(),
            label.getElementId(),
            label.getProcessKey(),
            changePoint,
            properties.getCorrelationWindow());
    List<CorrelatedChange> correlated =
        correlation.correlate(label.getElementId(), label.getProcessKey(), changePoint, candidates);

    return PerformanceInsightEntity.createIfJustified(
        label.getEnvironmentId(),
        null,
        label.getElementId(),
        label.getProcessKey(),
        snapshot,
        correlated,
        properties.getMinCorrelationScore());
  }

  private static double divide(long numerator, long denominator) {
    return denominator == 0 ? 0.0 : (double) numerator / denominator;
  }
}
