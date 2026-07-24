package com.reportplatform.core.admin.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record AdminId(UUID value) implements ValueObject {
    public AdminId {
        Objects.requireNonNull(value, "AdminId value must not be null");
    }
    public static AdminId of(UUID v) { return new AdminId(v); }
    public static AdminId newId() { return new AdminId(UUID.randomUUID()); }

    @Override
    public String toString() { return value.toString(); }
}
