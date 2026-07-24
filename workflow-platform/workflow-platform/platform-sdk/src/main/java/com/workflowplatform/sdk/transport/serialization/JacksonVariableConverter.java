package com.workflowplatform.sdk.transport.serialization;

import com.workflowplatform.sdk.api.VariableConverter;

import java.util.Map;

/**
 * Default {@link VariableConverter} backed by the SDK's shared
 * {@link JsonMapper}. Every {@code Job.getAs(Class)} and every
 * {@code @Variable}/{@code @Variables} resolution flows through this
 * class so scalar and POJO coercion stays consistent.
 */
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