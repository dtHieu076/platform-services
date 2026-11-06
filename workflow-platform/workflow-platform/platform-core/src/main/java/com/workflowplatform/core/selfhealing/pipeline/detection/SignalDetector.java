package com.workflowplatform.core.selfhealing.pipeline.detection;

import com.workflowplatform.core.selfhealing.domain.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.vo.DetectionSignal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SignalDetector {

  FailureType type();

  List<DetectionSignal> detect(UUID environmentId, Instant since);
}
