package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thrown by the SDK's argument resolver when a required variable is
 * missing from the job payload (US-055, US-061).
 *
 * <p>
 * Carries structured metadata so the auto-generated fail message and
 * log entries can point the operator directly at the root cause: the
 * handler method, the parameter name, the variable key that was missing,
 * and the list of variables that WERE available.
 *
 * <p>
 * <b>Not retryable</b> — the framework auto-dispatches
 * {@code fail()} with {@code retries=0}.
 *
 * <p>
 * Example message:
 * 
 * <pre>
 * Required variable 'amount' is missing.
 *   Handler:   PaymentHandler.handle
 *   Parameter: BigDecimal amount
 *   Available: [orderId, email]
 *   Job Key:   1234567890
 * </pre>
 */
public final class MissingVariableException extends HandlerMappingException {

    private static final long serialVersionUID = 1L;

    private final String variableName;
    private final String handlerName;
    private final String parameterName;
    private final List<String> availableVariables;
    private final Long jobKey;

    public MissingVariableException(
            String variableName,
            String handlerName,
            String parameterName,
            List<String> availableVariables,
            Long jobKey,
            String message) {
        super(message);
        this.variableName = Objects.requireNonNull(variableName, "variableName must not be null");
        this.handlerName = handlerName;
        this.parameterName = parameterName;
        this.availableVariables = availableVariables == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(availableVariables);
        this.jobKey = jobKey;
    }

    /** Returns the name of the variable that was expected but missing. */
    public String getVariableName() {
        return variableName;
    }

    /**
     * Returns the qualified name of the handler method (e.g.
     * "PaymentHandler.handle"), or null if unknown.
     */
    public String getHandlerName() {
        return handlerName;
    }

    /**
     * Returns the parameter that expected the missing variable (e.g. "BigDecimal
     * amount"), or null if unknown.
     */
    public String getParameterName() {
        return parameterName;
    }

    /**
     * Returns the variables that were actually present on the job (never null, may
     * be empty).
     */
    public List<String> getAvailableVariables() {
        return availableVariables;
    }

    /**
     * Returns the Zeebe job key, or null if the exception was raised outside a job
     * dispatch context.
     */
    public Long getJobKey() {
        return jobKey;
    }
}