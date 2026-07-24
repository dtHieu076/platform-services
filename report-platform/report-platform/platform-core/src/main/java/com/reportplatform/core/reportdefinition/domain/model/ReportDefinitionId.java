package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record ReportDefinitionId(UUID value) implements ValueObject {
    public ReportDefinitionId { Objects.requireNonNull(value, "ReportDefinitionId value"); }
    public static ReportDefinitionId of(UUID v) { return new ReportDefinitionId(v); }
    public static ReportDefinitionId newId() { return new ReportDefinitionId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
