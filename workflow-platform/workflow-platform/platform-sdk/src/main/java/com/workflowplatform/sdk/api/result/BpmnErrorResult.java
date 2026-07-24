package com.workflowplatform.sdk.api.result;

import java.util.Map;
import java.util.Objects;

import com.workflowplatform.sdk.api.JobResult;

/**
 * A {@link JobResult} indicating a business-level BPMN error that the
 * process diagram is expected to handle via an Error Boundary Event
 * (US-047, US-057).
 *
 * <p>
 * On receipt, the Platform calls Zeebe {@code ThrowErrorCommand}. If
 * the deployed BPMN declares a matching Error Boundary Event, the engine
 * routes the token along the boundary path (typically leading to a
 * refund, retry, or notification subflow). If no matching boundary
 * exists, Zeebe treats the error as an {@code UNHANDLED_ERROR_EVENT}
 * incident.
 *
 * <p>
 * <b>Semantic distinction from {@link FailResult}</b> (BR-033):
 * <ul>
 * <li>A FailResult reports a <em>problem</em> — the platform records an
 * incident, retries, and pages the operator.</li>
 * <li>A BpmnErrorResult reports a <em>legitimate business outcome</em>
 * — the process continues along a different (still expected) path.
 * No incident is created.</li>
 * </ul>
 *
 * <p>
 * <b>errorCode contract</b> (BR-019): the code MUST be one of the
 * error codes declared in the deployed BPMN. The Platform rejects
 * unknown codes to prevent handlers from creating out-of-model flow
 * paths.
 *
 * <p>
 * Instances are immutable. Prefer the fluent DSL over direct
 * construction:
 * 
 * <pre>
 * return JobResult.bpmnError("PAYMENT_DECLINED", "Card declined by bank");
 * return JobResult.bpmnError("PAYMENT_DECLINED", "Card declined")
 *         .withVariables(Map.of("declineReason", "INSUFFICIENT_FUNDS"));
 * </pre>
 */
public final class BpmnErrorResult extends JobResult {

    private final String errorCode;
    private final String errorMessage;
    private final Map<String, Object> variables;

    /**
     * Constructs a BpmnErrorResult.
     *
     * @param errorCode    BPMN error code declared in the process
     *                     definition; must not be null
     * @param errorMessage human-readable description; may be null
     * @param variables    variables to merge into the instance before the
     *                     error boundary fires; null becomes an empty map
     */
    public BpmnErrorResult(String errorCode, String errorMessage, Map<String, Object> variables) {
        this.errorCode = requireNonNull(errorCode, "errorCode");
        this.errorMessage = errorMessage;
        this.variables = freezeVariables(variables);
    }

    /** Returns the BPMN error code (never null). */
    public String getErrorCode() {
        return errorCode;
    }

    /** Returns the human-readable description, or null if not set. */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Returns the variables to attach to the error event
     * (never null, may be empty, always immutable).
     */
    public Map<String, Object> getVariables() {
        return variables;
    }

    /**
     * Returns a new BpmnErrorResult with the given variables, keeping the
     * current {@code errorCode} and {@code errorMessage}.
     *
     * @param variables new variables; null becomes an empty map
     */
    public BpmnErrorResult withVariables(Map<String, Object> variables) {
        return new BpmnErrorResult(errorCode, errorMessage, variables);
    }

    /**
     * Returns a new BpmnErrorResult with the given error message, keeping
     * the current {@code errorCode} and {@code variables}.
     *
     * @param errorMessage new message; null clears any previously set
     *                     message
     */
    public BpmnErrorResult withErrorMessage(String errorMessage) {
        return new BpmnErrorResult(errorCode, errorMessage, variables);
    }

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
        return "BpmnErrorResult[errorCode=" + errorCode
                + ", errorMessage=" + errorMessage
                + ", variableCount=" + variables.size()
                + "]";
    }
}