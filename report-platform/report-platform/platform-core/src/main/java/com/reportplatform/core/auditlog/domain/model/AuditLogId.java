package com.reportplatform.core.auditlog.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record AuditLogId(UUID value) implements ValueObject {
    public AuditLogId {
        Objects.requireNonNull(value, "AuditLogId value must not be null");
    }
    public static AuditLogId newId() { return new AuditLogId(UUID.randomUUID()); }
    public static AuditLogId of(UUID v) { return new AuditLogId(v); }
    @Override public String toString() { return value.toString(); }
}
