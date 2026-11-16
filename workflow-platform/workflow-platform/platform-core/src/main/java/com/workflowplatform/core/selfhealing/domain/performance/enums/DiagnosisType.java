package com.workflowplatform.core.selfhealing.domain.performance.enums;

import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public enum DiagnosisType {
  RESOURCE_CONTENTION,
  LOGIC_REGRESSION,
  CONFIG_MISMATCH,
  CAPACITY_SHORTAGE,
  TRAFFIC_SHIFT,
  DEGRADING_TREND,
  IDLE_WORKER,
  UNUSED_ELEMENT,
  UNKNOWN;

  public boolean isSuppressed() {
    return this == UNKNOWN || this == TRAFFIC_SHIFT;
  }

  public boolean isInformational() {
    return this == DEGRADING_TREND || this == IDLE_WORKER || this == UNUSED_ELEMENT;
  }

  public static DiagnosisType determine(SignalSnapshot snapshot, List<CorrelatedChange> changes) {
    double zP95 = snapshot.badZ(SignalSnapshot.Signal.LATENCY_P95);
    double zP99 = snapshot.badZ(SignalSnapshot.Signal.LATENCY_P99);
    double zThroughput = snapshot.badZ(SignalSnapshot.Signal.THROUGHPUT);
    double zRetry = snapshot.badZ(SignalSnapshot.Signal.RETRY_RATE);
    double zActivation = snapshot.badZ(SignalSnapshot.Signal.ACTIVATION_LATENCY);

    Set<String> changeTypes =
        changes.stream().map(CorrelatedChange::changeType).collect(Collectors.toSet());

    if (zActivation > 2.0 && zThroughput > 2.0) {
      return CAPACITY_SHORTAGE;
    }
    if (zP95 > 2.0 && changeTypes.contains("WORKER_VERSION_CHANGED")) {
      return RESOURCE_CONTENTION;
    }
    if (zP95 > 2.0 && zRetry > 2.0 && changeTypes.contains("TOPIC_CONFIG_CHANGED")) {
      return CONFIG_MISMATCH;
    }
    if (zP95 > 2.0 && changeTypes.contains("PROCESS_DEPLOYED")) {
      return LOGIC_REGRESSION;
    }
    if (zP99 > 2.0 && zP95 < 2.0 && zThroughput < 2.0) {
      return TRAFFIC_SHIFT;
    }
    return UNKNOWN;
  }
}
