package com.workflowplatform.core.selfhealing.pipeline.context.evidence;

import com.workflowplatform.core.selfhealing.domain.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.vo.Finding;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class TypeDriftExtractor implements EvidenceExtractor {

  private static final List<String> TYPE_HINTS =
      List.of(
          "classcastexception",
          "numberformatexception",
          "cannot be cast",
          "cannot convert",
          "expected type",
          "type mismatch");

  @Override
  public EvidenceGroup supportedGroup() {
    return EvidenceGroup.TYPE_DRIFT;
  }

  @Override
  public List<Finding> extract(FailureContext ctx) {
    List<Finding> out = new ArrayList<>();
    for (var job : ctx.failedJobs()) {
      String msg = job.errorMessage();
      if (msg == null) continue;
      String lower = msg.toLowerCase(Locale.ROOT);
      if (TYPE_HINTS.stream().noneMatch(lower::contains)) continue;

      out.add(
          new Finding(
              computeEvidenceId(EvidenceGroup.TYPE_DRIFT, msg),
              EvidenceGroup.TYPE_DRIFT,
              "Error indicates type/format drift: " + truncate(msg, 300),
              "job:" + job.zeebeJobKey(),
              0.75));
    }
    return out;
  }

  private static String truncate(String s, int max) {
    return s.length() > max ? s.substring(0, max) : s;
  }
}
