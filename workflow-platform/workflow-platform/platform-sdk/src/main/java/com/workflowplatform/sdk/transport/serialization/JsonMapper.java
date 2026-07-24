package com.workflowplatform.sdk.transport.serialization;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * Central JSON serialization utility shared by every layer of the SDK
 * that touches JSON: DTO serialization, response envelope parsing, and
 * the default {@code VariableConverter} implementation.
 *
 * <p>
 * Configuration:
 * <ul>
 * <li><b>LOWER_CAMEL_CASE</b> field naming, matching the Platform's
 * Jackson configuration and the DTOs in {@code dto/*};</li>
 * <li><b>JavaTimeModule</b> registered — {@code Instant},
 * {@code Duration}, {@code LocalDate} etc. serialize as ISO-8601
 * strings, not epoch numbers;</li>
 * <li><b>WRITE_DATES_AS_TIMESTAMPS = false</b> — ISO-8601 wins;</li>
 * <li><b>FAIL_ON_UNKNOWN_PROPERTIES = false</b> — tolerant of
 * backend-side field additions the SDK does not yet know about.
 * This is essential for forward-compatibility during rolling
 * upgrades.</li>
 * </ul>
 *
 * <p>
 * The class is a static utility. Callers who need the underlying
 * {@link ObjectMapper} directly (typically the Jackson-backed
 * {@code VariableConverter}) can retrieve it via {@link #objectMapper()}.
 *
 * <p>
 * All parse/write errors are wrapped in {@link IllegalArgumentException}
 * with a short summary so callers do not need to declare Jackson's
 * checked-exception hierarchy on their signatures.
 */
public final class JsonMapper {

    private static final ObjectMapper MAPPER = buildDefaultMapper();

    private JsonMapper() {
    }

    /**
     * Returns the singleton {@link ObjectMapper}. Prefer the static
     * helpers ({@link #writeValueAsString(Object)},
     * {@link #readValue(String, Class)}, ...) unless you specifically
     * need the mapper for a lower-level operation.
     */
    public static ObjectMapper objectMapper() {
        return MAPPER;
    }

    // -----------------------------------------------------------------
    // Write
    // -----------------------------------------------------------------

    /**
     * Serializes an object to a JSON string.
     *
     * @throws IllegalArgumentException if serialization fails
     */
    public static String writeValueAsString(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "Failed to serialize " + (value == null ? "null" : value.getClass().getSimpleName())
                            + " to JSON: " + ex.getMessage(),
                    ex);
        }
    }

    // -----------------------------------------------------------------
    // Read
    // -----------------------------------------------------------------

    /**
     * Deserializes a JSON string into an instance of the given type.
     *
     * @throws IllegalArgumentException if parsing fails or the JSON does
     *                                  not match the target shape
     */
    public static <T> T readValue(String json, Class<T> type) {
        try {
            return MAPPER.readValue(json, type);
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "Failed to deserialize JSON into " + type.getSimpleName()
                            + ": " + ex.getMessage(),
                    ex);
        }
    }

    /**
     * Parses a JSON string into a tree of {@link JsonNode}s.
     *
     * @throws IllegalArgumentException if parsing fails
     */
    public static JsonNode readTree(String json) {
        try {
            return MAPPER.readTree(json == null || json.isBlank() ? "{}" : json);
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "Failed to parse JSON tree: " + ex.getMessage(), ex);
        }
    }

    // -----------------------------------------------------------------
    // Convert (in-memory tree <-> POJO / POJO <-> POJO)
    // -----------------------------------------------------------------

    /**
     * Converts a {@link JsonNode} to a POJO of the given type. Used by
     * the response parser to unwrap the envelope's {@code data} field
     * without allocating an intermediate JSON string.
     */
    public static <T> T treeToValue(JsonNode node, Class<T> type) {
        try {
            return MAPPER.treeToValue(node, type);
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "Failed to convert JSON tree into " + type.getSimpleName()
                            + ": " + ex.getMessage(),
                    ex);
        }
    }

    /**
     * Converts an arbitrary source value (typically a {@code Map} or a
     * simple scalar) into the requested target type. Used by the default
     * {@code VariableConverter} implementation.
     */
    public static <T> T convertValue(Object source, Class<T> targetType) {
        try {
            return MAPPER.convertValue(source, targetType);
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "Failed to convert value to " + targetType.getSimpleName()
                            + ": " + ex.getMessage(),
                    ex);
        }
    }

    // -----------------------------------------------------------------
    // Mapper builder
    // -----------------------------------------------------------------

    private static ObjectMapper buildDefaultMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.setPropertyNamingStrategy(PropertyNamingStrategies.LOWER_CAMEL_CASE);
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return mapper;
    }
}