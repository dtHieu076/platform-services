package com.workflowplatform.sdk.api.result;

import java.util.Map;
import java.util.Objects;

import com.workflowplatform.sdk.api.JobResult;

/**
 * A {@link JobResult} indicating that the job succeeded, optionally
 * carrying output variables that will be merged into the process instance
 * before the token advances (US-045, US-057).
 *
 * <p>
 * Instances are immutable. Prefer the fluent DSL over direct
 * construction:
 * 
 * <pre>
 * return JobResult.complete(Map.of("paidAt", Instant.now()));
 * return JobResult.complete().withVariables(vars);
 * </pre>
 *
 * <p>
 * The variables map is defensively copied at construction time and
 * exposed as an unmodifiable view; external mutation of the source map
 * has no effect on the CompleteResult.
 */
public final class CompleteResult extends JobResult {

    private final Map<String, Object> variables;

    /**
     * Constructs a CompleteResult with the given output variables.
     *
     * @param variables output variables; null is treated as an empty map
     */
    public CompleteResult(Map<String, Object> variables) {
        this.variables = freezeVariables(variables);
    }

    /**
     * Returns the output variables (never null, may be empty, always
     * immutable).
     */
    public Map<String, Object> getVariables() {
        return variables;
    }

    /**
     * Returns a new CompleteResult with the given variables, replacing any
     * previously set. This method never mutates the receiver.
     *
     * @param variables new output variables; null becomes an empty map
     */
    public CompleteResult withVariables(Map<String, Object> variables) {
        return new CompleteResult(variables);
    }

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