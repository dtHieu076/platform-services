package com.workflowplatform.core.selfhealing.pipeline.context.evidence;

import com.workflowplatform.core.selfhealing.domain.enums.EvidenceGroup;
import com.workflowplatform.core.selfhealing.domain.vo.FailureContext;
import com.workflowplatform.core.selfhealing.domain.vo.Finding;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class BlastRadiusExtractor implements EvidenceExtractor {

  @Override
  public EvidenceGroup supportedGroup() {
    return EvidenceGroup.BLAST_RADIUS;
  }

  @Override
  public List<Finding> extract(FailureContext ctx) {
    int count = ctx.failure().getAffectedInstanceCount();
    if (count <= 0) return List.of();

    String content =
        "Blast radius: "
            + count
            + " instance(s) affected for job type "
            + ctx.failure().getJobType()
            + " at element "
            + ctx.failure().getElementId();
    return List.of(
        new Finding(
            computeEvidenceId(EvidenceGroup.BLAST_RADIUS, content),
            EvidenceGroup.BLAST_RADIUS,
            content,
            "failure:" + ctx.failure().getId(),
            count > 5 ? 0.9 : 0.6));
  }
}
