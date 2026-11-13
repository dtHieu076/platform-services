package com.workflowplatform.core.selfhealing.domain.incident.vo;

import com.workflowplatform.core.selfhealing.domain.incident.enums.EvidenceGroup;
import java.util.Objects;

public record Finding(
    String evidenceId, EvidenceGroup group, String content, String dataRef, Double confidence) {

  public Finding {
    Objects.requireNonNull(evidenceId, "evidenceId");
    Objects.requireNonNull(group, "group");
    content = content == null ? "" : content;
    if (content.length() > 2000) content = content.substring(0, 2000);
  }
}
