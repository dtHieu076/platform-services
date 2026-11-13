package com.workflowplatform.core.selfhealing.agents.incident.detector;

import com.workflowplatform.core.selfhealing.domain.incident.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.incident.vo.DetectionSignal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SignalDetector {

  FailureType type();

  List<DetectionSignal> detect(UUID environmentId, Instant since);
}
