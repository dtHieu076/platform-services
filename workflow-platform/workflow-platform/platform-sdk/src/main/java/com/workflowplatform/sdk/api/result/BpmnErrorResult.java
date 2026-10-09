package com.workflowplatform.sdk.api.result;

import java.util.Map;
import java.util.Objects;

public final class BpmnErrorResult extends JobResult {

  private final String errorCode;
  private final String errorMessage;
  private final Map<String, Object> variables;

  public BpmnErrorResult(String errorCode, String errorMessage, Map<String, Object> variables) {
    this.errorCode = requireNonNull(errorCode, "errorCode");
    this.errorMessage = errorMessage;
    this.variables = freezeVariables(variables);
  }

  // --- Getter ---

  public String getErrorCode() {
    return errorCode;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public Map<String, Object> getVariables() {
    return variables;
  }

  // --- With-er (trả bản mới, giữ nguyên các field còn lại) ---

  public BpmnErrorResult withVariables(Map<String, Object> variables) {
    return new BpmnErrorResult(errorCode, errorMessage, variables);
  }

  public BpmnErrorResult withErrorMessage(String errorMessage) {
    return new BpmnErrorResult(errorCode, errorMessage, variables);
  }

  // --- Object contract ---

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof BpmnErrorResult)) {
      return false;
    }
    BpmnErrorResult other = (BpmnErrorResult) o;
    return Objects.equals(errorCode, other.errorCode)
        && Objects.equals(errorMessage, other.errorMessage)
        && Objects.equals(variables, other.variables);
  }

  @Override
  public int hashCode() {
    return Objects.hash(errorCode, errorMessage, variables);
  }

  @Override
  public String toString() {
    return "BpmnErrorResult[errorCode="
        + errorCode
        + ", errorMessage="
        + errorMessage
        + ", variableCount="
        + variables.size()
        + "]";
  }
}
