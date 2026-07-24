package com.reportplatform.core.provider.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record ProviderId(UUID value) implements ValueObject {
    public ProviderId { Objects.requireNonNull(value, "ProviderId value must not be null"); }
    public static ProviderId of(UUID v) { return new ProviderId(v); }
    public static ProviderId newId() { return new ProviderId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
