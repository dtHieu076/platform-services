package com.workflowplatform.sdk.api.exception;

import java.util.Objects;

/**
 * Thrown by the SDK's argument resolver when a variable exists on the
 * job payload but its value cannot be converted to the type expected by
 * the handler parameter (US-055, US-061).
 *
 * <p>
 * Common causes:
 * <ul>
 * <li>A String value where a numeric type is expected (e.g. "abc" →
 * BigDecimal);</li>
 * <li>An enum value that does not match any declared constant;</li>
 * <li>A JSON object shape that does not match the target POJO.</li>
 * </ul>
 *
 * <p>
 * <b>Not retryable</b> — the framework auto-dispatches
 * {@code fail()} with {@code retries=0}.
 *
 * <p>
 * Example message:
 * 
 * <pre>
 * Cannot convert variable 'amount' to BigDecimal.
 *   Handler:  PaymentHandler.handle
 *   Received: 'abc' (type: String)
 *   Expected: BigDecimal (numeric value, e.g., 100.50)
 *   Job Key:  1234567890
 * </pre>
 */
public final class VariableTypeException extends HandlerMappingException {

    private static final long serialVersionUID = 1L;

    private final String variableName;
    private final Object receivedValue;
    private final Class<?> expectedType;
    private final String handlerName;
    private final Long jobKey;

    public VariableTypeException(
            String variableName,
            Object receivedValue,
            Class<?> expectedType,
            String handlerName,
            Long jobKey,
            String message,
            Throwable cause) {
        super(message, cause);
        this.variableName = Objects.requireNonNull(variableName, "variableName must not be null");
        this.receivedValue = receivedValue;
        this.expectedType = Objects.requireNonNull(expectedType, "expectedType must not be null");
        this.handlerName = handlerName;
        this.jobKey = jobKey;
    }

    /** Returns the variable name that failed conversion. */
    public String getVariableName() {
        return variableName;
    }

    /** Returns the raw value that was received (may be null). */
    public Object getReceivedValue() {
        return receivedValue;
    }

    /**
     * Returns the class name of the received value, or "null" if the value was
     * null.
     */
    public String getReceivedTypeName() {
        return receivedValue == null ? "null" : receivedValue.getClass().getName();
    }

    /** Returns the type the handler expected. */
    public Class<?> getExpectedType() {
        return expectedType;
    }

    /** Returns the qualified name of the handler method, or null if unknown. */
    public String getHandlerName() {
        return handlerName;
    }

    /**
     * Returns the Zeebe job key, or null if the exception was raised outside a job
     * dispatch context.
     */
    public Long getJobKey() {
        return jobKey;
    }
}