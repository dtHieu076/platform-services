package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record JobId(UUID value) implements ValueObject {
    public JobId { Objects.requireNonNull(value, "JobId value"); }
    public static JobId of(UUID v) { return new JobId(v); }
    public static JobId newId() { return new JobId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
