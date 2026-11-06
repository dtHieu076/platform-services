package com.workflowplatform.core.selfhealing.pipeline.context.evidence;

import com.workflowplatform.core.selfhealing.domain.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.vo.Finding;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RetryPatternExtractor implements EvidenceExtractor {

  @Override
  public EvidenceGroup supportedGroup() {
    return EvidenceGroup.RETRY_PATTERN;
  }

  @Override
  public List<Finding> extract(FailureContext ctx) {
    List<Finding> out = new ArrayList<>();
    for (var job : ctx.failedJobs()) {
      int retries = job.retryCount() == null ? 0 : job.retryCount();
      int remaining = job.retryRemaining() == null ? 0 : job.retryRemaining();
      if (retries <= 0) continue;

      String pattern = remaining == 0 ? "exhausted" : "partial";
      String content =
          "Retry pattern=" + pattern + ": retries=" + retries + ", remaining=" + remaining;
      out.add(
          new Finding(
              computeEvidenceId(EvidenceGroup.RETRY_PATTERN, content),
              EvidenceGroup.RETRY_PATTERN,
              content,
              "job:" + job.zeebeJobKey(),
              remaining == 0 ? 0.8 : 0.4));
    }
    return out;
  }
}
