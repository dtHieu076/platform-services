package com.reportplatform.core.reportdefinition.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record ReportDefinitionVersionId(UUID value) implements ValueObject {
    public ReportDefinitionVersionId { Objects.requireNonNull(value, "ReportDefinitionVersionId value"); }
    public static ReportDefinitionVersionId of(UUID v) { return new ReportDefinitionVersionId(v); }
    public static ReportDefinitionVersionId newId() { return new ReportDefinitionVersionId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
