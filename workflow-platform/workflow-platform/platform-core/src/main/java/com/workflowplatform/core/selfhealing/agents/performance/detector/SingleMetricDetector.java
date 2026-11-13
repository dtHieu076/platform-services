package com.workflowplatform.core.selfhealing.agents.performance.detector;

import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component("singleMetricDetector")
@Profile("evaluation")
public class SingleMetricDetector implements PerformanceDetectorStrategy {

  private static final SignalSnapshot.Signal SIGNAL = SignalSnapshot.Signal.LATENCY_P95;
  private static final int COHERENCE_MIN_ANOMALIES = 1;
  private static final double COHERENCE_EXTREME_Z = 100.0;

  @Override
  public SignalSnapshot evaluate(
      Map<SignalSnapshot.Signal, Double> currentValues,
      Map<SignalSnapshot.Signal, Double> baselineMeans,
      Map<SignalSnapshot.Signal, Double> baselineStds,
      Map<SignalSnapshot.Signal, Double> weights,
      Instant windowStart,
      Instant windowEnd) {
    Map<SignalSnapshot.Signal, Double> zScores = new EnumMap<>(SignalSnapshot.Signal.class);
    Double c = currentValues.get(SIGNAL);
    Double m = baselineMeans.get(SIGNAL);
    Double sd = baselineStds.get(SIGNAL);
    if (c != null && m != null && sd != null && sd > 0.0) {
      zScores.put(SIGNAL, (c - m) / sd);
    }
    return new SignalSnapshot(
        currentValues,
        zScores,
        weights,
        windowStart,
        windowEnd,
        COHERENCE_MIN_ANOMALIES,
        COHERENCE_EXTREME_Z);
  }
}
