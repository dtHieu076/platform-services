package com.workflowplatform.sdk.transport.serialization;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * ObjectMapper singleton cấu hình: LOWER_CAMEL_CASE, JavaTimeModule,
 * FAIL_ON_UNKNOWN_PROPERTIES=false.
 */
public final class JsonMapper {

  private static final ObjectMapper MAPPER = buildDefaultMapper();

  private JsonMapper() {}

  public static ObjectMapper objectMapper() {
    return MAPPER;
  }

  // -----------------------------------------------------------------
  // Write
  // -----------------------------------------------------------------

  public static String writeValueAsString(Object value) {
    try {
      return MAPPER.writeValueAsString(value);
    } catch (Exception ex) {
      throw new IllegalArgumentException(
          "Failed to serialize "
              + (value == null ? "null" : value.getClass().getSimpleName())
              + " to JSON: "
              + ex.getMessage(),
          ex);
    }
  }

  // -----------------------------------------------------------------
  // Read
  // -----------------------------------------------------------------

  public static <T> T readValue(String json, Class<T> type) {
    try {
      return MAPPER.readValue(json, type);
    } catch (Exception ex) {
      throw new IllegalArgumentException(
          "Failed to deserialize JSON into " + type.getSimpleName() + ": " + ex.getMessage(), ex);
    }
  }

  public static JsonNode readTree(String json) {
    try {
      return MAPPER.readTree(json == null || json.isBlank() ? "{}" : json);
    } catch (Exception ex) {
      throw new IllegalArgumentException("Failed to parse JSON tree: " + ex.getMessage(), ex);
    }
  }

  // -----------------------------------------------------------------
  // Convert (in-memory tree <-> POJO / POJO <-> POJO)
  // -----------------------------------------------------------------

  public static <T> T treeToValue(JsonNode node, Class<T> type) {
    try {
      return MAPPER.treeToValue(node, type);
    } catch (Exception ex) {
      throw new IllegalArgumentException(
          "Failed to convert JSON tree into " + type.getSimpleName() + ": " + ex.getMessage(), ex);
    }
  }

  public static <T> T convertValue(Object source, Class<T> targetType) {
    try {
      return MAPPER.convertValue(source, targetType);
    } catch (Exception ex) {
      throw new IllegalArgumentException(
          "Failed to convert value to " + targetType.getSimpleName() + ": " + ex.getMessage(), ex);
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
