package com.workflowplatform.sdk.api;

import java.util.Map;

/**
 * Strategy interface used by {@link Job#getAs(Class)} to deserialize
 * a job's variable map into a plain Java POJO.
 *
 * <p>
 * The {@code api/} package deliberately carries no JSON dependency,
 * so the actual conversion is delegated to an implementation registered
 * by the SDK's transport layer (typically Jackson-backed, declared in
 * {@code transport/serialization/}).
 *
 * <p>
 * Implementations MUST:
 * <ul>
 * <li>be thread-safe — a single instance is shared across every worker
 * thread;</li>
 * <li>throw an {@link IllegalArgumentException} when the map cannot be
 * converted (so {@link Job#getAs(Class)} can wrap it in a
 * {@link com.workflowplatform.sdk.api.exception.VariableTypeException}
 * with actionable context).</li>
 * </ul>
 */
public interface VariableConverter {

    /**
     * Converts the given variable map into an instance of the requested
     * POJO class.
     *
     * @param variables  the source variable map; never null (an empty map
     *                   is passed for jobs with no variables)
     * @param targetType the POJO class to instantiate; never null
     * @param <T>        the target type
     * @return a populated instance
     * @throws IllegalArgumentException if conversion fails
     */
    <T> T convert(Map<String, Object> variables, Class<T> targetType);

    /**
     * Converts a single value (typically already extracted from a
     * variable map) into the requested type. Used by
     * {@link Job#getVariable(String, Class)} for scalar coercion of
     * primitives, enums, {@link java.time.Instant}, etc.
     *
     * @param value      the raw value; may be null
     * @param targetType the requested type; never null
     * @param <T>        the target type
     * @return the converted value, or null if the input was null
     * @throws IllegalArgumentException if conversion fails
     */
    <T> T convertValue(Object value, Class<T> targetType);
}