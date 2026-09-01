package com.workflowplatform.core.processdefinition.domain.valueobject;

public record ArchiveReason(String value) {
    public ArchiveReason { java.util.Objects.requireNonNull(value, "archiveReason"); value=value.trim(); if(value.length()<10) throw new IllegalArgumentException("archiveReason must be at least 10 characters"); }
    public static ArchiveReason of(String value) { return new ArchiveReason(value); }
}
