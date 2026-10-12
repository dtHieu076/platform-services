package com.workflowplatform.core.processinstance.dto.request;

public record GetProcessInstanceDetailRequest(
    Boolean includeVariables, Boolean includeActiveElements) {

  public boolean includeVariablesOrDefault() {
    return includeVariables == null || includeVariables;
  }

  public boolean includeActiveElementsOrDefault() {
    return includeActiveElements == null || includeActiveElements;
  }
}
