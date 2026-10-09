package com.workflowplatform.sdk.api.transport;

import java.util.Map;

/**
 * SPI để convert giữa Map<String, Object> và POJO/scalar. Implement mặc định là
 * JacksonVariableConverter.
 */
public interface VariableConverter {

  <T> T convert(Map<String, Object> variables, Class<T> targetType);

  <T> T convertValue(Object value, Class<T> targetType);
}
