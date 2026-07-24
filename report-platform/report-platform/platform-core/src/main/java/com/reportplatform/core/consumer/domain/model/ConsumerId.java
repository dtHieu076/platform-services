package com.reportplatform.core.consumer.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record ConsumerId(UUID value) implements ValueObject {
    public ConsumerId { Objects.requireNonNull(value, "ConsumerId value must not be null"); }
    public static ConsumerId of(UUID v) { return new ConsumerId(v); }
    public static ConsumerId newId() { return new ConsumerId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
