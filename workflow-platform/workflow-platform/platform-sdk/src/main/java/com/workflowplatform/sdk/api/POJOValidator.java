package com.workflowplatform.sdk.api;

/**
 * SPI hook that lets an add-on module (typically
 * {@code platform-sdk-spring}) run Bean Validation on POJOs resolved
 * by the SDK's {@code @Variables} argument resolver (US-062 Scenario 5).
 *
 * <p>
 * {@code api/} defines the SPI; the concrete implementation lives
 * in {@code platform-sdk-spring.validation.JakartaValidatorAdapter}
 * and is wired via {@code PlatformAutoConfiguration} only when
 * {@code jakarta.validation-api} is available on the classpath.
 *
 * <p>
 * When no validator is registered, {@code VariablesResolver} treats
 * validation as an opt-out and returns the POJO as-is.
 */
public interface POJOValidator {

    /**
     * Validates the given POJO. Implementations MUST throw
     * {@link com.workflowplatform.sdk.api.exception.VariableValidationException}
     * on any violation and return silently otherwise.
     *
     * @param pojo        the deserialized POJO; never null
     * @param handlerName qualified handler name for error messages;
     *                    may be null when unknown
     * @param jobKey      the current Zeebe job key for error messages;
     *                    may be null in test scenarios
     */
    void validate(Object pojo, String handlerName, Long jobKey);
}