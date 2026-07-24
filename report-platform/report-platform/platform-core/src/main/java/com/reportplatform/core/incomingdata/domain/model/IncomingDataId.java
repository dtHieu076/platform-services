package com.reportplatform.core.incomingdata.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record IncomingDataId(UUID value) implements ValueObject {
    public IncomingDataId { Objects.requireNonNull(value, "IncomingDataId value"); }
    public static IncomingDataId of(UUID v) { return new IncomingDataId(v); }
    public static IncomingDataId newId() { return new IncomingDataId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
