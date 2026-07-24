package com.reportplatform.core.incomingdata.domain.model;

import com.reportplatform.core.incomingdata.domain.event.IncomingDataClaimedEvent;
import com.reportplatform.core.incomingdata.domain.event.IncomingDataConsumedEvent;
import com.reportplatform.core.incomingdata.domain.event.IncomingDataExpiredEvent;
import com.reportplatform.core.incomingdata.domain.event.IncomingDataReceivedEvent;
import com.reportplatform.core.incomingdata.domain.exception.InvalidIncomingDataStatusTransitionException;
import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root — IncomingData.
 *
 * <p>Đại diện cho 1 lô dữ liệu mà Provider push lên platform, gắn với 1
 * {@link CorrelationId}. Job sau đó "claim" data này để render report.
 *
 * <p>Invariant:
 * <ul>
 *   <li>Chỉ 1 job có thể claim (transition PENDING → CLAIMED một chiều).</li>
 *   <li>Consume chỉ được sau claim.</li>
 *   <li>Expire chỉ được từ PENDING hoặc CLAIMED (không expire CONSUMED).</li>
 *   <li>expiresAt > receivedAt (invariant về TTL).</li>
 * </ul>
 *
 * <p>{@code providerId} lưu dưới dạng UUID (snapshot, không dùng ProviderId VO
 * để tránh cross-context ở domain — feature provider có VO riêng).
 */
public final class IncomingData extends AggregateRoot {

    private final IncomingDataId id;
    private final TenantId tenantId;
    private final UUID providerId;
    private final CorrelationId correlationId;
    private final DataPayload payload;
    private IncomingDataStatus status;
    private final Instant receivedAt;
    private final Instant expiresAt;
    private UUID claimedByJobId;
    private Instant claimedAt;
    private Instant consumedAt;

    private IncomingData(IncomingDataId id, TenantId tenantId, UUID providerId,
                         CorrelationId correlationId, DataPayload payload,
                         IncomingDataStatus status, Instant receivedAt, Instant expiresAt,
                         UUID claimedByJobId, Instant claimedAt, Instant consumedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.providerId = Objects.requireNonNull(providerId, "providerId");
        this.correlationId = Objects.requireNonNull(correlationId, "correlationId");
        this.payload = Objects.requireNonNull(payload, "payload");
        this.status = Objects.requireNonNull(status, "status");
        this.receivedAt = Objects.requireNonNull(receivedAt, "receivedAt");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt");
        if (!expiresAt.isAfter(receivedAt)) {
            throw new IllegalArgumentException("expiresAt must be after receivedAt");
        }
        this.claimedByJobId = claimedByJobId;
        this.claimedAt = claimedAt;
        this.consumedAt = consumedAt;
    }

    /** Nhận data mới từ provider. TTL do application service quyết (theo config). */
    public static IncomingData receive(TenantId tenantId, UUID providerId,
                                       CorrelationId correlationId, DataPayload payload,
                                       Instant expiresAt) {
        Instant now = Instant.now();
        IncomingData d = new IncomingData(
                IncomingDataId.newId(), tenantId, providerId, correlationId, payload,
                IncomingDataStatus.PENDING, now, expiresAt,
                null, null, null
        );
        d.registerEvent(IncomingDataReceivedEvent.of(d.id, tenantId, providerId, correlationId));
        return d;
    }

    public static IncomingData reconstitute(IncomingDataId id, TenantId tenantId, UUID providerId,
                                            CorrelationId correlationId, DataPayload payload,
                                            IncomingDataStatus status, Instant receivedAt,
                                            Instant expiresAt, UUID claimedByJobId,
                                            Instant claimedAt, Instant consumedAt) {
        return new IncomingData(id, tenantId, providerId, correlationId, payload, status,
                receivedAt, expiresAt, claimedByJobId, claimedAt, consumedAt);
    }

    // ---- Behavior ----------------------------------------------------------

    public void claimBy(UUID jobId) {
        Objects.requireNonNull(jobId, "jobId");
        if (!this.status.canBeClaimed()) {
            throw new InvalidIncomingDataStatusTransitionException(
                    this.id, this.status, IncomingDataStatus.CLAIMED);
        }
        this.status = IncomingDataStatus.CLAIMED;
        this.claimedByJobId = jobId;
        this.claimedAt = Instant.now();
        registerEvent(IncomingDataClaimedEvent.of(this.id, this.tenantId, this.correlationId, jobId));
    }

    public void markConsumed() {
        if (!this.status.canBeConsumed()) {
            throw new InvalidIncomingDataStatusTransitionException(
                    this.id, this.status, IncomingDataStatus.CONSUMED);
        }
        this.status = IncomingDataStatus.CONSUMED;
        this.consumedAt = Instant.now();
        registerEvent(IncomingDataConsumedEvent.of(this.id, this.tenantId, this.correlationId));
    }

    public void markExpired() {
        if (this.status == IncomingDataStatus.CONSUMED
                || this.status == IncomingDataStatus.EXPIRED) {
            throw new InvalidIncomingDataStatusTransitionException(
                    this.id, this.status, IncomingDataStatus.EXPIRED);
        }
        this.status = IncomingDataStatus.EXPIRED;
        registerEvent(IncomingDataExpiredEvent.of(this.id, this.tenantId, this.correlationId));
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(this.expiresAt) && this.status == IncomingDataStatus.PENDING;
    }

    // ---- Getters -----------------------------------------------------------

    public IncomingDataId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public UUID providerId() { return providerId; }
    public CorrelationId correlationId() { return correlationId; }
    public DataPayload payload() { return payload; }
    public IncomingDataStatus status() { return status; }
    public Instant receivedAt() { return receivedAt; }
    public Instant expiresAt() { return expiresAt; }
    public UUID claimedByJobId() { return claimedByJobId; }
    public Instant claimedAt() { return claimedAt; }
    public Instant consumedAt() { return consumedAt; }
}
