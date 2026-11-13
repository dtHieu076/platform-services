package com.workflowplatform.core.selfhealing.domain.bpmn.vo;

import com.workflowplatform.core.selfhealing.domain.bpmn.enums.AntiPatternSeverity;
import java.util.Objects;

public record AntiPatternSpec(
    String ruleId,
    String title,
    String description,
    AntiPatternSeverity defaultSeverity) {

  public AntiPatternSpec {
    Objects.requireNonNull(ruleId, "ruleId");
    Objects.requireNonNull(title, "title");
    defaultSeverity = defaultSeverity == null ? AntiPatternSeverity.MEDIUM : defaultSeverity;
  }
}
