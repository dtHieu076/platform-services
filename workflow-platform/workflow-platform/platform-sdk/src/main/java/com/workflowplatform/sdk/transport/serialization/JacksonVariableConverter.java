package com.workflowplatform.sdk.transport.serialization;

import com.workflowplatform.sdk.api.transport.VariableConverter;
import java.util.Map;

/** Implementation của VariableConverter dùng JsonMapper. */
public final class JacksonVariableConverter implements VariableConverter {

  @Override
  public <T> T convert(Map<String, Object> variables, Class<T> targetType) {
    return JsonMapper.convertValue(variables, targetType);
  }

  @Override
  public <T> T convertValue(Object value, Class<T> targetType) {
    if (value == null) {
      return null;
    }
    return JsonMapper.convertValue(value, targetType);
  }
}
