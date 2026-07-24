package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate riêng — job thất bại vĩnh viễn (hết số lần retry) được chuyển vào đây.
 * Admin có thể xem, requeue thủ công, hoặc discard.
 */
public final class DeadLetterRecord extends AggregateRoot {

    private final UUID id;
    private final JobId jobId;
    private final TenantId tenantId;
    private final String lastFailureReason;
    private final int totalAttempts;
    private final Instant deadLetteredAt;
    private boolean resolved;

    private DeadLetterRecord(UUID id, JobId jobId, TenantId tenantId, String lastFailureReason,
                             int totalAttempts, Instant deadLetteredAt, boolean resolved) {
        this.id = Objects.requireNonNull(id, "id");
        this.jobId = Objects.requireNonNull(jobId, "jobId");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.lastFailureReason = Objects.requireNonNull(lastFailureReason, "lastFailureReason");
        this.totalAttempts = totalAttempts;
        this.deadLetteredAt = Objects.requireNonNull(deadLetteredAt, "deadLetteredAt");
        this.resolved = resolved;
    }

    public static DeadLetterRecord create(JobId jobId, TenantId tenantId, String reason, int attempts) {
        return new DeadLetterRecord(UUID.randomUUID(), jobId, tenantId, reason, attempts,
                Instant.now(), false);
    }

    public static DeadLetterRecord reconstitute(UUID id, JobId jobId, TenantId tenantId, String reason,
                                                int attempts, Instant deadLetteredAt, boolean resolved) {
        return new DeadLetterRecord(id, jobId, tenantId, reason, attempts, deadLetteredAt, resolved);
    }

    /** Admin đánh dấu đã xử lý (requeue thành công hoặc discard). */
    public void markResolved() { this.resolved = true; }

    public UUID id() { return id; }
    public JobId jobId() { return jobId; }
    public TenantId tenantId() { return tenantId; }
    public String lastFailureReason() { return lastFailureReason; }
    public int totalAttempts() { return totalAttempts; }
    public Instant deadLetteredAt() { return deadLetteredAt; }
    public boolean resolved() { return resolved; }
}
