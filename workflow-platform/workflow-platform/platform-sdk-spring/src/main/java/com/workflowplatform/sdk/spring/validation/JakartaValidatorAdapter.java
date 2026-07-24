package com.workflowplatform.sdk.spring.validation;

import com.workflowplatform.sdk.api.exception.VariableValidationException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adapter that runs Jakarta Bean Validation on POJOs resolved by the
 * SDK's {@code VariablesResolver} when the parameter also carries
 * {@code @Valid} (US-062 Scenario 5).
 *
 * <p>
 * The SDK's core {@code api/} package is deliberately free of any
 * validation dependency (Vòng 1 rule). This adapter lives in
 * {@code platform-sdk-spring} because Jakarta Validation is only ever
 * present alongside a Spring Boot starter chain in practice.
 *
 * <p>
 * <b>How it plugs in.</b> {@code VariablesResolver} accepts an
 * optional {@code POJOValidator} SPI (an interface defined in
 * {@code api/}). At auto-configuration time, this adapter is registered
 * as the concrete implementation of that SPI whenever
 * {@code jakarta.validation.Validator} is available on the classpath.
 *
 * <p>
 * Violation summaries are handed to
 * {@link VariableValidationException} as plain strings so the exception
 * itself stays free of the Jakarta Validation types — matching the
 * shape declared in Vòng 1 Phần 1.
 */
public final class JakartaValidatorAdapter {

    private static final Logger LOG = LoggerFactory.getLogger(JakartaValidatorAdapter.class);

    private final Validator validator;

    public JakartaValidatorAdapter(Validator validator) {
        this.validator = Objects.requireNonNull(validator, "validator must not be null");
        LOG.debug("JakartaValidatorAdapter initialized with validator {}",
                validator.getClass().getSimpleName());
    }

    /**
     * Runs validation on the given POJO. Returns silently on success;
     * throws {@link VariableValidationException} on any violation.
     *
     * @param pojo        the deserialized {@code @Variables} value
     * @param handlerName qualified handler name for the exception message
     * @param jobKey      the Zeebe job key for the exception message
     */
    public void validate(Object pojo, String handlerName, Long jobKey) {
        if (pojo == null) {
            return;
        }
        Set<ConstraintViolation<Object>> violations = validator.validate(pojo);
        if (violations.isEmpty()) {
            return;
        }
        List<String> messages = violations.stream()
                .map(JakartaValidatorAdapter::formatViolation)
                .collect(Collectors.toList());
        throw new VariableValidationException(
                pojo.getClass(),
                messages,
                handlerName,
                jobKey,
                "Validation failed on " + pojo.getClass().getSimpleName()
                        + " for handler " + (handlerName != null ? handlerName : "<unknown>")
                        + " on job " + jobKey
                        + " (" + violations.size() + " violation(s))");
    }

    // -----------------------------------------------------------------
    // Internals
    // -----------------------------------------------------------------

    private static String formatViolation(ConstraintViolation<?> v) {
        String path = v.getPropertyPath() != null ? v.getPropertyPath().toString() : "<root>";
        Object invalidValue = v.getInvalidValue();
        String received = invalidValue == null ? "null" : "'" + invalidValue + "'";
        return path + ": " + v.getMessage() + " (received: " + received + ")";
    }
}