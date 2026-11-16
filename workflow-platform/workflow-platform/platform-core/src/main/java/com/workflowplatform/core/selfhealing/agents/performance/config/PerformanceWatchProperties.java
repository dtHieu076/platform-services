package com.workflowplatform.core.selfhealing.agents.performance.config;

import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "platform.selfhealing.performance")
@Getter
@Setter
public class PerformanceWatchProperties {

  private Duration watchWindow = Duration.ofMinutes(60);
  private long watchIntervalMs = 900_000L;
  private long initialDelayMs = 60_000L;
  private Duration baselineLookback = Duration.ofDays(14);
  private Duration correlationWindow = Duration.ofMinutes(60);
  private double minCorrelationScore = 0.5;
  private int baselineMinSamples = 6;

  private int learningMinHours = 12;
  private int learningMinBuckets = 3;

  private int staleAfterHours = 6;

  private boolean trendDetectionEnabled = true;
  private int trendWindowDays = 7;
  private double trendThresholdPct = 20.0;
  private int trendDedupeHours = 24;

  private boolean staticInsightsEnabled = true;
  private int staticIdleWorkerDays = 7;
  private int staticUnusedElementDays = 14;
  private long staticPollIntervalMs = 1_800_000L;

  private Map<SignalSnapshot.Signal, Double> signalWeights = defaultWeights();

  private static Map<SignalSnapshot.Signal, Double> defaultWeights() {
    Map<SignalSnapshot.Signal, Double> m = new EnumMap<>(SignalSnapshot.Signal.class);
    for (SignalSnapshot.Signal s : SignalSnapshot.Signal.values()) {
      m.put(s, s.getDefaultWeight());
    }
    return m;
  }
}
