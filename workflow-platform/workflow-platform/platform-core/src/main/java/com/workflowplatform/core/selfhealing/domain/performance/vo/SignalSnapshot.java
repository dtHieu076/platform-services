package com.workflowplatform.core.selfhealing.domain.performance.vo;

import java.time.Instant;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SignalSnapshot {

  public enum Signal {
    LATENCY_P95(true, 0.25),
    LATENCY_P99(true, 0.10),
    THROUGHPUT(false, 0.25),
    RETRY_RATE(true, 0.20),
    ACTIVATION_LATENCY(true, 0.10),
    WORKER_HEARTBEAT_JITTER(true, 0.10);

    private final boolean badWhenHigher;
    private final double defaultWeight;

    Signal(boolean badWhenHigher, double defaultWeight) {
      this.badWhenHigher = badWhenHigher;
      this.defaultWeight = defaultWeight;
    }

    public boolean isBadWhenHigher() {
      return badWhenHigher;
    }

    public double getDefaultWeight() {
      return defaultWeight;
    }
  }

  private final Map<Signal, Double> currentValues;
  private final Map<Signal, Double> zScores;
  private final Map<Signal, Double> weights;
  private final Instant timeWindowStart;
  private final Instant timeWindowEnd;
  private final int coherenceMinAnomalies;
  private final double coherenceExtremeZ;

  public SignalSnapshot(
      Map<Signal, Double> currentValues,
      Map<Signal, Double> zScores,
      Map<Signal, Double> weights,
      Instant timeWindowStart,
      Instant timeWindowEnd,
      int coherenceMinAnomalies,
      double coherenceExtremeZ) {
    this.currentValues = Collections.unmodifiableMap(new LinkedHashMap<>(currentValues));
    this.zScores = Collections.unmodifiableMap(new LinkedHashMap<>(zScores));
    this.weights = Collections.unmodifiableMap(new LinkedHashMap<>(weights));
    this.timeWindowStart = timeWindowStart;
    this.timeWindowEnd = timeWindowEnd;
    this.coherenceMinAnomalies = coherenceMinAnomalies;
    this.coherenceExtremeZ = coherenceExtremeZ;
  }

  public double z(Signal signal) {
    return zScores.getOrDefault(signal, 0.0);
  }

  public double badZ(Signal signal) {
    double z = z(signal);
    return signal.isBadWhenHigher() ? Math.max(0, z) : Math.max(0, -z);
  }

  public int anomalyCount() {
    int count = 0;
    for (Signal signal : zScores.keySet()) {
      if (badZ(signal) > 2.0) count++;
    }
    return count;
  }

  public double maxBadZ() {
    double max = 0.0;
    for (Signal signal : zScores.keySet()) {
      double bad = badZ(signal);
      if (bad > max) max = bad;
    }
    return max;
  }

  public double weightedScore() {
    double score = 0.0;
    for (Signal signal : zScores.keySet()) {
      double bad = badZ(signal);
      if (bad <= 2.0) continue;
      score += weights.getOrDefault(signal, signal.getDefaultWeight()) * bad;
    }
    return score;
  }

  public boolean isCoherent() {
    return anomalyCount() >= coherenceMinAnomalies || maxBadZ() >= coherenceExtremeZ;
  }

  public String toBreakdownJson() {
    StringBuilder sb = new StringBuilder("{");
    Iterator<Signal> it = zScores.keySet().iterator();
    while (it.hasNext()) {
      Signal signal = it.next();
      sb.append('"')
          .append(signal.name())
          .append("\":{")
          .append("\"v\":")
          .append(String.format("%.3f", currentValues.getOrDefault(signal, 0.0)))
          .append(",\"z\":")
          .append(String.format("%.3f", z(signal)))
          .append(",\"w\":")
          .append(String.format("%.3f", weights.getOrDefault(signal, signal.getDefaultWeight())))
          .append('}');
      if (it.hasNext()) sb.append(',');
    }
    return sb.append('}').toString();
  }

  public Instant timeWindowStart() {
    return timeWindowStart;
  }

  public Instant timeWindowEnd() {
    return timeWindowEnd;
  }

  public Map<Signal, Double> currentValues() {
    return currentValues;
  }

  public Map<Signal, Double> zScores() {
    return zScores;
  }

  public Map<Signal, Double> weights() {
    return weights;
  }
}
