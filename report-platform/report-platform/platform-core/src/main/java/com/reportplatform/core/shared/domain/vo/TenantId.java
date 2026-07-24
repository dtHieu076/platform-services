package com.reportplatform.core.shared.domain.vo;

import com.reportplatform.core.shared.domain.ValueObject;

import java.util.Objects;
import java.util.UUID;

/**
 * VO định danh Tenant xuyên context.
 */
public record TenantId(UUID value) implements ValueObject {

    public TenantId {
        Objects.requireNonNull(value, "TenantId value must not be null");
    }

    public static TenantId of(UUID value) {
        return new TenantId(value);
    }

    public static TenantId of(String value) {
        Objects.requireNonNull(value, "TenantId string must not be null");
        try {
            return new TenantId(UUID.fromString(value));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("TenantId must be a valid UUID: " + value, e);
        }
    }

    public static TenantId newId() {
        return new TenantId(UUID.randomUUID());
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
