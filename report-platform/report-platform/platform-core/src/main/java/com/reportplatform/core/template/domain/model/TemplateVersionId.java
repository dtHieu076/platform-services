package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;
import java.util.Objects;
import java.util.UUID;

public record TemplateVersionId(UUID value) implements ValueObject {
    public TemplateVersionId { Objects.requireNonNull(value, "TemplateVersionId value must not be null"); }
    public static TemplateVersionId of(UUID v) { return new TemplateVersionId(v); }
    public static TemplateVersionId newId() { return new TemplateVersionId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
