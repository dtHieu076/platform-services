package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ProcessDescription(String value) {
    public ProcessDescription { if(value!=null && value.length()>4000) throw new IllegalArgumentException("description too long"); }
    public static ProcessDescription of(String value) { return new ProcessDescription(value); }
}
