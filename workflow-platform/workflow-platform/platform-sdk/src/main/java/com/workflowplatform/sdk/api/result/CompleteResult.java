package com.workflowplatform.sdk.api.result;

import java.util.Map;
import java.util.Objects;

public final class CompleteResult extends JobResult {

  private final Map<String, Object> variables;

  public CompleteResult(Map<String, Object> variables) {
    this.variables = freezeVariables(variables);
  }

  // --- Getter ---

  public Map<String, Object> getVariables() {
    return variables;
  }

  // --- With-er (trả bản mới, không sửa receiver) ---

  public CompleteResult withVariables(Map<String, Object> variables) {
    return new CompleteResult(variables);
  }

  // --- Object contract ---

  @Override
  public boolean equals(Object o) {
    if (this == o) {
      return true;
    }
    if (!(o instanceof CompleteResult)) {
      return false;
    }
    CompleteResult other = (CompleteResult) o;
    return Objects.equals(variables, other.variables);
  }

  @Override
  public int hashCode() {
    return Objects.hash(variables);
  }

  @Override
  public String toString() {
    return "CompleteResult[variableCount=" + variables.size() + "]";
  }
}
