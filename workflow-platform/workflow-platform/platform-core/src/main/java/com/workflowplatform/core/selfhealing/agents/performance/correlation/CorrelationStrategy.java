package com.workflowplatform.core.selfhealing.agents.performance.correlation;

import com.workflowplatform.core.selfhealing.agents.performance.source.ChangeEventReader;
import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import java.time.Instant;
import java.util.List;

public interface CorrelationStrategy {
  List<CorrelatedChange> correlate(
      String elementId,
      String processKey,
      Instant changePoint,
      List<ChangeEventReader.ChangeEventView> candidates);
}
