package com.reportplatform.core.tenant.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.domain.event.TenantStatusChangedEvent;
import com.reportplatform.core.tenant.domain.exception.InvalidTenantStatusTransitionException;

import java.util.Objects;
import java.util.Optional;

/**
 * Aggregate Root — Tenant.
 *
 * <p>Ràng buộc §7.1:
 * <ul>
 *   <li>Constructor private; tạo qua static factory {@link #create} / {@link #reconstitute}.</li>
 *   <li>Không có setter public. Mutate qua method có ngữ nghĩa ({@link #suspend}, ...).</li>
 *   <li>Không phụ thuộc Spring/JPA/Jackson.</li>
 *   <li>Emit {@link TenantStatusChangedEvent} qua {@code registerEvent}.</li>
 * </ul>
 */
public final class Tenant extends AggregateRoot {

    private final TenantId id;
    private final TenantCode tenantCode;
    private String name;
    private String description;
    private TenantStatus status;
    private TenantQuota quota;
    private S3Bucket s3Bucket;  // nullable

    private Tenant(TenantId id, TenantCode tenantCode, String name, String description,
                   TenantStatus status, TenantQuota quota, S3Bucket s3Bucket) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantCode = Objects.requireNonNull(tenantCode, "tenantCode");
        this.name = requireNonBlank(name, "name");
        this.description = description;
        this.status = Objects.requireNonNull(status, "status");
        this.quota = Objects.requireNonNull(quota, "quota");
        this.s3Bucket = s3Bucket;
    }

    /** Tạo Tenant mới. Trạng thái khởi tạo = ACTIVE. */
    public static Tenant create(TenantCode code, String name, String description,
                                TenantQuota quota, S3Bucket s3Bucket) {
        return new Tenant(TenantId.newId(), code, name, description,
                TenantStatus.ACTIVE, quota, s3Bucket);
    }

    /** Dựng lại từ persistence — KHÔNG emit event. Dùng bởi mapper. */
    public static Tenant reconstitute(TenantId id, TenantCode code, String name, String description,
                                      TenantStatus status, TenantQuota quota, S3Bucket s3Bucket) {
        return new Tenant(id, code, name, description, status, quota, s3Bucket);
    }

    // ---- Behavior ----------------------------------------------------------

    public void changeStatus(TenantStatus newStatus, String reason) {
        Objects.requireNonNull(newStatus, "newStatus");
        if (this.status == newStatus) {
            return; // idempotent
        }
        if (!this.status.canTransitionTo(newStatus)) {
            throw new InvalidTenantStatusTransitionException(this.id, this.status, newStatus);
        }
        TenantStatus old = this.status;
        this.status = newStatus;
        registerEvent(TenantStatusChangedEvent.of(this.id, old, newStatus, reason));
    }

    public void suspend(String reason) { changeStatus(TenantStatus.SUSPENDED, reason); }
    public void activate(String reason) { changeStatus(TenantStatus.ACTIVE, reason); }
    public void archive(String reason)  { changeStatus(TenantStatus.ARCHIVED, reason); }

    public void rename(String newName) {
        this.name = requireNonBlank(newName, "name");
    }

    public void updateDescription(String newDescription) {
        this.description = newDescription;
    }

    public void updateQuota(TenantQuota newQuota) {
        this.quota = Objects.requireNonNull(newQuota, "quota");
    }

    public void assignS3Bucket(S3Bucket bucket) {
        this.s3Bucket = bucket;
    }

    // ---- Getters (no setters) ----------------------------------------------

    public TenantId id() { return id; }
    public TenantCode tenantCode() { return tenantCode; }
    public String name() { return name; }
    public String description() { return description; }
    public TenantStatus status() { return status; }
    public TenantQuota quota() { return quota; }
    public Optional<S3Bucket> s3Bucket() { return Optional.ofNullable(s3Bucket); }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
