package com.workflowplatform.sdk.api.exception;

/**
 * Base class for errors raised when the SDK framework fails to resolve
 * a handler method's arguments before invoking the handler
 * (US-055, US-061, US-062).
 *
 * <p>
 * All mapping errors share these properties:
 * <ul>
 * <li><b>Fail-fast:</b> the handler method is NEVER called when this
 * is thrown (see BR-039).</li>
 * <li><b>No retry:</b> the framework auto-dispatches
 * {@code fail()} with {@code retries=0} because retrying will
 * always produce the same mapping error.</li>
 * <li><b>Actionable message:</b> subclasses MUST include enough
 * context in the message so the operator/developer can fix the
 * root cause (handler name, parameter name, received value,
 * expected type, ...).</li>
 * </ul>
 *
 * <p>
 * This class is intentionally abstract — always throw a concrete
 * subclass ({@link MissingVariableException}, {@link VariableTypeException},
 * {@link VariableValidationException}) so callers can react by type.
 */
public abstract class HandlerMappingException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected HandlerMappingException(String message) {
        super(message);
    }

    protected HandlerMappingException(String message, Throwable cause) {
        super(message, cause);
    }
}