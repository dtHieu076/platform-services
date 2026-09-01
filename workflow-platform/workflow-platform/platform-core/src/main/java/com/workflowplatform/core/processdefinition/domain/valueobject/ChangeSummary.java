package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ChangeSummary(String value) {
    public ChangeSummary { if(value!=null && value.length()>2000) throw new IllegalArgumentException("changeSummary too long"); }
    public static ChangeSummary of(String value) { return new ChangeSummary(value); }
}
