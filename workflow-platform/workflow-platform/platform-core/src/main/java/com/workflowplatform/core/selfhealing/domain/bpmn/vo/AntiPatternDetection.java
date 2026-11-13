package com.workflowplatform.core.selfhealing.domain.bpmn.vo;

import java.util.Objects;

public record AntiPatternDetection(
    AntiPatternSpec spec,
    String elementId,
    String elementName,
    String details,
    String suggestedPatch) {

  public AntiPatternDetection {
    Objects.requireNonNull(spec, "spec");
    Objects.requireNonNull(elementId, "elementId");
    details = details == null ? "" : details;
    suggestedPatch = suggestedPatch == null ? "" : suggestedPatch;
  }
}
