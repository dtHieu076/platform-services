package com.reportplatform.core.template.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record TemplateId(UUID value) implements ValueObject {
    public TemplateId { Objects.requireNonNull(value, "TemplateId value must not be null"); }
    public static TemplateId of(UUID v) { return new TemplateId(v); }
    public static TemplateId newId() { return new TemplateId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
