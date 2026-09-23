package com.workflowplatform.sdk.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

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