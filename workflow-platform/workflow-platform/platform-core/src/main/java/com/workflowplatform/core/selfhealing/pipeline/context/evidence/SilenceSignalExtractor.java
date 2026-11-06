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
public class SilenceSignalExtractor implements EvidenceExtractor {

  private static final Duration STALE_HEARTBEAT = Duration.ofMinutes(2);

  @Override
  public EvidenceGroup supportedGroup() {
    return EvidenceGroup.SILENCE_SIGNAL;
  }

  @Override
  public List<Finding> extract(FailureContext ctx) {
    if (ctx.workers().isEmpty()) return List.of();
    Instant now = Instant.now();
    List<Finding> out = new ArrayList<>();
    for (var worker : ctx.workers()) {
      if (worker.lastHeartbeat() == null) continue;
      Duration since = Duration.between(worker.lastHeartbeat(), now);
      if (since.compareTo(STALE_HEARTBEAT) < 0) continue;
      String content =
          "Worker " + worker.workerId() + " heartbeat stale for " + since.toSeconds() + "s";
      out.add(
          new Finding(
              computeEvidenceId(EvidenceGroup.SILENCE_SIGNAL, content),
              EvidenceGroup.SILENCE_SIGNAL,
              content,
              "worker:" + worker.workerId(),
              0.7));
    }
    return out;
  }
}
