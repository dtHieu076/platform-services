package com.workflowplatform.core.identityaccess.organization.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "organizations")
@Getter
@Setter
@NoArgsConstructor
public class OrganizationEntity {

    public static final String PLAN_FREE = "free";
    public static final String PLAN_PRO = "pro";
    public static final String PLAN_ENTERPRISE = "enterprise";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_SUSPENDED = "suspended";
    public static final String STATUS_DELETED = "deleted";

    private static final Pattern SLUG_PATTERN = Pattern.compile("^[a-z0-9](?:[a-z0-9-]{0,62}[a-z0-9])?$");

    @Id
    private UUID id;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "slug", nullable = false, length = 64)
    private String slug;

    @Column(name = "owner_user_id", nullable = false)
    private UUID ownerUserId;

    @Column(name = "plan", nullable = false, length = 32)
    private String plan;

    @Column(name = "status", nullable = false, length = 32)
    private String status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> settings;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static OrganizationEntity create(
            String name, String slug, UUID ownerUserId, String plan) {
        Objects.requireNonNull(ownerUserId, "ownerUserId");
        OrganizationEntity entity = new OrganizationEntity();
        entity.setId(UUID.randomUUID());
        entity.setName(validateName(name));
        entity.setSlug(validateSlug(slug));
        entity.setOwnerUserId(ownerUserId);
        entity.setPlan(validatePlan(plan));
        entity.setStatus(STATUS_ACTIVE);
        entity.setSettings(Map.of());
        entity.setDeletedAt(null);
        return entity;
    }

    public void rename(String nextName, String nextSlug) {
        assertNotDeleted();
        this.name = validateName(nextName);
        if (nextSlug != null && !nextSlug.isBlank()) {
            this.slug = validateSlug(nextSlug);
        }
    }

    public void transferOwnership(UUID nextOwnerUserId) {
        assertNotDeleted();
        this.ownerUserId = Objects.requireNonNull(nextOwnerUserId, "ownerUserId");
    }

    public void changePlan(String nextPlan) {
        assertNotDeleted();
        this.plan = validatePlan(nextPlan);
    }

    public void softDelete(Instant now) {
        if (this.deletedAt != null)
            return;
        Objects.requireNonNull(now, "now");
        this.status = STATUS_DELETED;
        this.deletedAt = now;
    }

    public boolean isDeleted() {
        return this.deletedAt != null || STATUS_DELETED.equalsIgnoreCase(status);
    }

    public boolean isActive() {
        return this.deletedAt == null && STATUS_ACTIVE.equalsIgnoreCase(status);
    }

    private void assertNotDeleted() {
        if (isDeleted()) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "ORGANIZATION_ALREADY_DELETED");
        }
    }

    private static String validateName(String value) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NAME_REQUIRED");
        }
        String normalized = value.trim();
        if (normalized.length() < 2 || normalized.length() > 255) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR, "ORGANIZATION_NAME_LENGTH_INVALID");
        }
        return normalized;
    }

    private static String validateSlug(String value) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_SLUG_REQUIRED");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!SLUG_PATTERN.matcher(normalized).matches()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_SLUG_INVALID");
        }
        return normalized;
    }

    private static String validatePlan(String value) {
        if (value == null || value.isBlank())
            return PLAN_FREE;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (!normalized.equals(PLAN_FREE)
                && !normalized.equals(PLAN_PRO)
                && !normalized.equals(PLAN_ENTERPRISE)) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "ORGANIZATION_PLAN_INVALID");
        }
        return normalized;
    }
}