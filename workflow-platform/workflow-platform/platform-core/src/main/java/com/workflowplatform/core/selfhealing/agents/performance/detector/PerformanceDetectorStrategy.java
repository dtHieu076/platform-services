package com.workflowplatform.core.selfhealing.agents.performance.detector;

import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import java.time.Instant;
import java.util.Map;

public interface PerformanceDetectorStrategy {
  SignalSnapshot evaluate(
      Map<SignalSnapshot.Signal, Double> currentValues,
      Map<SignalSnapshot.Signal, Double> baselineMeans,
      Map<SignalSnapshot.Signal, Double> baselineStds,
      Map<SignalSnapshot.Signal, Double> weights,
      Instant windowStart,
      Instant windowEnd);
}
