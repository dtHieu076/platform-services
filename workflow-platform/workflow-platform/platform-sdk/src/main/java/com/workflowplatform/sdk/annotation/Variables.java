package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Deserializes the entire variable map (or a nested key) of a Job into
 * a POJO parameter (US-062).
 *
 * <p>
 * Example — full map:
 * 
 * <pre>
 *   public class PaymentInput {
 *       private String orderId;
 *       private BigDecimal amount;
 *       // getters, setters
 *   }
 *
 *   {@literal @}JobWorker(topic = "payment-process")
 *   public JobResult handle({@literal @}Variables PaymentInput input) {
 *       // input.getOrderId() etc.
 *   }
 * </pre>
 *
 * <p>
 * Example — nested path:
 * 
 * <pre>
 *   {@literal @}JobWorker(topic = "payment-process")
 *   public JobResult handle(
 *       {@literal @}Variables(path = "customer") CustomerInfo customer
 *   ) {
 *       // Reads job.variables.customer as a CustomerInfo POJO.
 *   }
 * </pre>
 *
 * <p>
 * <b>Restrictions:</b> at most one {@code @Variables} parameter per
 * handler method; the framework rejects methods with two or more at
 * registration time.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Variables {

    /**
     * Nested key path within the variable map. Empty string (default)
     * means "deserialize the whole map into the POJO".
     *
     * <p>
     * Only single-level lookups are supported in the MVP; a value of
     * {@code "customer.address"} is treated as the literal top-level
     * key {@code "customer.address"}, not as {@code customer → address}.
     * Nested-path traversal is a V2 enhancement.
     */
    String path() default "";

    /**
     * Whether the path (or root map) must resolve to a non-null value.
     * Default true. When false, a missing path yields a null POJO
     * parameter.
     */
    boolean required() default true;
}