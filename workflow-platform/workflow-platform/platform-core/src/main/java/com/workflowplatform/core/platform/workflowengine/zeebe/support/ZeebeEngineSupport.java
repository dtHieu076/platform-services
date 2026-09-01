package com.workflowplatform.core.platform.workflowengine.zeebe.support;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineId;
import java.util.Map;
import java.util.Objects;

public final class ZeebeEngineSupport {
    public static final WorkflowEngineId ENGINE_ID = new WorkflowEngineId("zeebe");

    private ZeebeEngineSupport() {
    }

    public static long positiveReference(String value, String field) {
        Objects.requireNonNull(value, field);
        final long parsed;
        try {
            parsed = Long.parseLong(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(field + " must contain a numeric Zeebe key", exception);
        }
        if (parsed <= 0L) {
            throw new IllegalArgumentException(field + " must contain a positive Zeebe key");
        }
        return parsed;
    }

    public static Map<String, Object> variables(Map<String, Object> variables) {
        return variables == null ? Map.of() : Map.copyOf(variables);
    }
}
