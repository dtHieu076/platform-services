package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ZeebeProcessDefinitionKey(Long value) {
    public ZeebeProcessDefinitionKey { java.util.Objects.requireNonNull(value, "zeebeProcessDefinitionKey"); if(value<=0) throw new IllegalArgumentException("zeebeProcessDefinitionKey must be positive"); }
    public static ZeebeProcessDefinitionKey of(Long value) { return new ZeebeProcessDefinitionKey(value); }
}
