package com.workflowplatform.sdk.api.exception;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thrown by the SDK's argument resolver when a {@code @Variables} POJO
 * parameter fails Jakarta Bean Validation (US-062).
 *
 * <p>
 * Only raised when:
 * <ul>
 * <li>the parameter is annotated with {@code @Variables} <b>and</b>
 * {@code @Valid};</li>
 * <li>{@code jakarta.validation-api} is present on the classpath;</li>
 * <li>a validator implementation (e.g. Hibernate Validator) is available.</li>
 * </ul>
 *
 * <p>
 * <b>Not retryable</b> — the framework auto-dispatches
 * {@code fail()} with {@code errorCode="HANDLER_VALIDATION_ERROR"} and
 * {@code retries=0}.
 *
 * <p>
 * The list of violations is exposed as plain strings (not
 * {@code ConstraintViolation} objects) so this class stays free of any
 * Jakarta Validation dependency and remains loadable even when the
 * validation API is absent from the classpath.
 */
public final class VariableValidationException extends HandlerMappingException {

    private static final long serialVersionUID = 1L;

    private final Class<?> pojoType;
    private final List<String> violations;
    private final String handlerName;
    private final Long jobKey;

    public VariableValidationException(
            Class<?> pojoType,
            List<String> violations,
            String handlerName,
            Long jobKey,
            String message) {
        super(message);
        this.pojoType = Objects.requireNonNull(pojoType, "pojoType must not be null");
        this.violations = violations == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(violations);
        this.handlerName = handlerName;
        this.jobKey = jobKey;
    }

    /** Returns the POJO class that failed validation. */
    public Class<?> getPojoType() {
        return pojoType;
    }

    /**
     * Returns validation violation descriptions in the format
     * {@code "fieldName: constraint message (received: 'value')"}.
     * Never null, may be empty.
     */
    public List<String> getViolations() {
        return violations;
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

    /** Returns the number of validation violations. */
    public int getViolationCount() {
        return violations.size();
    }
}