package com.workflowplatform.core.selfhealing.pipeline.context.evidence;

import com.workflowplatform.core.selfhealing.domain.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.vo.Finding;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ChangeCorrelationExtractor implements EvidenceExtractor {

  private static final Duration CORRELATION_WINDOW = Duration.ofMinutes(30);

  @Override
  public EvidenceGroup supportedGroup() {
    return EvidenceGroup.CHANGE_CORRELATION;
  }

  @Override
  public List<Finding> extract(FailureContext ctx) {
    Instant failureTime = ctx.failure().getDetectedAt();
    if (failureTime == null) return List.of();

    List<Finding> out = new ArrayList<>();
    for (FailureContext.ChangeSignal change : ctx.recentChanges()) {
      if (change.changedAt() == null) continue;
      Duration delta = Duration.between(change.changedAt(), failureTime);
      if (delta.isNegative() || delta.compareTo(CORRELATION_WINDOW) > 0) continue;

      String content =
          "Change "
              + change.eventType()
              + " on "
              + change.targetType()
              + ":"
              + change.targetId()
              + " happened "
              + delta.toMinutes()
              + "min before failure";
      out.add(
          new Finding(
              computeEvidenceId(EvidenceGroup.CHANGE_CORRELATION, content),
              EvidenceGroup.CHANGE_CORRELATION,
              content,
              "change:" + change.targetType() + ":" + change.targetId(),
              0.85));
    }
    return out;
  }
}
