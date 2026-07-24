package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Signals a business-level BPMN error thrown intentionally by a handler
 * (US-047, US-057).
 *
 * <p>
 * <b>This is NOT a failure.</b> It is a legitimate business outcome
 * that the BPMN diagram is designed to handle via an Error Boundary Event:
 * <ul>
 * <li>a payment gateway declining a card,</li>
 * <li>an insufficient balance,</li>
 * <li>a KYC check refusing the customer,</li>
 * <li>...</li>
 * </ul>
 *
 * <p>
 * When a handler throws this exception, the SDK framework auto-dispatches
 * {@code throwBpmnError(errorCode, message, variables)} to the Platform,
 * which forwards it to Zeebe's {@code ThrowErrorCommand}. The engine then
 * routes the token along the matching error boundary path instead of
 * treating the job as failed.
 *
 * <p>
 * <b>Important:</b> {@code errorCode} MUST match an error declared in
 * the deployed BPMN. The Platform rejects unknown codes to prevent
 * handlers from creating out-of-model flow paths (see BR-019).
 *
 * <p>
 * <b>Design note:</b> this class intentionally does NOT extend
 * {@link PlatformException}. A generic {@code catch (PlatformException)}
 * clause must not accidentally swallow business errors.
 */
public final class BpmnErrorException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final String errorCode;
    private final Map<String, Object> variables;

    /**
     * Constructs a BPMN error with an error code and message.
     *
     * @param errorCode the BPMN error code declared in the process
     *                  definition (e.g. "PAYMENT_DECLINED"); must not be null
     * @param message   human-readable description of the business error;
     *                  may be null
     */
    public BpmnErrorException(String errorCode, String message) {
        this(errorCode, message, null);
    }

    /**
     * Constructs a BPMN error with an error code, message, and additional
     * variables that will be merged into the process instance before the
     * error boundary event fires.
     *
     * @param errorCode the BPMN error code; must not be null
     * @param message   human-readable description; may be null
     * @param variables optional variables to attach to the error;
     *                  null becomes an empty map
     */
    public BpmnErrorException(String errorCode, String message, Map<String, Object> variables) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        this.variables = variables == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(variables);
    }

    /** Returns the BPMN error code (never null). */
    public String getErrorCode() {
        return errorCode;
    }

    /**
     * Returns the variables to attach to the BPMN error event
     * (never null, may be empty and is always immutable).
     */
    public Map<String, Object> getVariables() {
        return variables;
    }

    @Override
    public String toString() {
        return "BpmnErrorException[errorCode=" + errorCode
                + ", message=" + getMessage()
                + ", variableCount=" + variables.size()
                + "]";
    }
}