package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects a single Job variable into a handler-method parameter (US-061).
 *
 * <p>
 * Example:
 * 
 * <pre>
 *   {@literal @}JobWorker(topic = "payment-process")
 *   public JobResult handle(
 *       {@literal @}Variable("orderId") String orderId,
 *       {@literal @}Variable("amount") BigDecimal amount,
 *       {@literal @}Variable(value = "currency", defaultValue = "VND") String currency,
 *       {@literal @}Variable(value = "note", required = false) String note
 *   ) {
 *       // ...
 *   }
 * </pre>
 *
 * <p>
 * <b>Resolution rules:</b>
 * <ul>
 * <li>The variable is looked up by {@link #value()} in
 * {@code job.getVariables()};</li>
 * <li>if absent and {@link #required()} is true (default), the
 * framework throws {@code MissingVariableException} without ever
 * calling the handler (BR-039);</li>
 * <li>if absent and {@link #defaultValue()} is non-empty, the default
 * string is coerced into the parameter type;</li>
 * <li>if present but not directly assignable to the parameter type,
 * the SDK's {@code VariableConverter} attempts a type coercion —
 * failure throws {@code VariableTypeException}.</li>
 * </ul>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Variable {

    /** The variable key to look up on the Job. Required. */
    String value();

    /**
     * Whether the variable must be present on the Job. Default true.
     * Ignored when {@link #defaultValue()} is non-empty (a default
     * makes the parameter effectively optional).
     */
    boolean required() default true;

    /**
     * Optional default value, applied when the variable is missing from
     * the Job. Passed through the {@code VariableConverter} so a string
     * like {@code "0"} coerces into an {@code Integer} correctly.
     *
     * <p>
     * Empty string ({@code ""}) means "no default set" rather than
     * "the empty string is the default". If you genuinely want an empty
     * string default, mark the parameter {@code required = false} and
     * assign inside the method body.
     */
    String defaultValue() default "";
}