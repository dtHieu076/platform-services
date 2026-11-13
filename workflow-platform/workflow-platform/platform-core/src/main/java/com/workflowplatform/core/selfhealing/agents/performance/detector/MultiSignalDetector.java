package com.workflowplatform.core.selfhealing.agents.performance.detector;

import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component("multiSignalDetector")
public class MultiSignalDetector implements PerformanceDetectorStrategy {

  private static final int COHERENCE_MIN_ANOMALIES = 2;
  private static final double COHERENCE_EXTREME_Z = 4.0;

  @Override
  public SignalSnapshot evaluate(
      Map<SignalSnapshot.Signal, Double> currentValues,
      Map<SignalSnapshot.Signal, Double> baselineMeans,
      Map<SignalSnapshot.Signal, Double> baselineStds,
      Map<SignalSnapshot.Signal, Double> weights,
      Instant windowStart,
      Instant windowEnd) {
    Map<SignalSnapshot.Signal, Double> zScores = new EnumMap<>(SignalSnapshot.Signal.class);
    for (SignalSnapshot.Signal signal : currentValues.keySet()) {
      Double c = currentValues.get(signal);
      Double m = baselineMeans.get(signal);
      Double sd = baselineStds.get(signal);
      if (c == null || m == null || sd == null || sd <= 0.0) continue;
      zScores.put(signal, (c - m) / sd);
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
