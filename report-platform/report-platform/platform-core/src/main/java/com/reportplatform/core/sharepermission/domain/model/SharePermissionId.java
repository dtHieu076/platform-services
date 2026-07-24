package com.reportplatform.core.sharepermission.domain.model;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

public record SharePermissionId(UUID value) implements ValueObject {
    public SharePermissionId { Objects.requireNonNull(value, "SharePermissionId value"); }
    public static SharePermissionId of(UUID v) { return new SharePermissionId(v); }
    public static SharePermissionId newId() { return new SharePermissionId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
