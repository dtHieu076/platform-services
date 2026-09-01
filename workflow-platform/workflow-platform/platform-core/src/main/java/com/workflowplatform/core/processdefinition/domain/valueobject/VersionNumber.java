package com.workflowplatform.core.processdefinition.domain.valueobject;

public record VersionNumber(int value) {
    public VersionNumber { if(value<1) throw new IllegalArgumentException("versionNumber must be positive"); }
    public static VersionNumber of(int value) { return new VersionNumber(value); }
}
