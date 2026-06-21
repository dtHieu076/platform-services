package com.reportplatform.core.job.entity;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.reportdefinition.entity.ReportDefinitionVersionEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "report_job")
public class ReportJobEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_definition_version_id", nullable = false)
    private ReportDefinitionVersionEntity reportDefinitionVersion;

    @Column(name = "correlation_id", length = 128)
    private String correlationId;

    @Column(name = "channel_requested", length = 8, nullable = false)
    @Enumerated(EnumType.STRING)
    private ChannelRequested channelRequested;

    @Column(name = "channel_resolved", length = 8)
    @Enumerated(EnumType.STRING)
    private ChannelResolved channelResolved;

    @Column(name = "auto_decision_reason", length = 64)
    private String autoDecisionReason;

    @Column(name = "params", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String params;

    // NEW: bổ sung theo logic-contracts.txt (BLOCKING gap #6) — lưu dữ liệu
    // NGUỒN thực tế dùng để render báo cáo (từ IncomingData, Pull callback,
    // hoặc chính params khi là inline-data flow). Tách biệt khỏi `params`:
    // params = tham số/filter của request gốc, resolvedDataPayload = dữ liệu
    // đã sẵn sàng đưa vào JasperFillService. Được set bởi
    // DataResolutionService.markResolved().
    @Column(name = "resolved_data_payload", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String resolvedDataPayload;

    @Column(name = "delivery_preference", columnDefinition = "JSONB")
    @JdbcTypeCode(SqlTypes.JSON)
    private String deliveryPreference;

    @Column(name = "status", length = 20, nullable = false)
    @Enumerated(EnumType.STRING)
    private JobStatus status;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "result_id")
    private java.util.UUID resultId;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    public enum ChannelRequested {
        AUTO, SYNC, ASYNC
    }

    public enum ChannelResolved {
        SYNC, ASYNC
    }

    public enum JobStatus {
        PENDING, RESOLVING_DATA, PROCESSING, RENDERING,
        AWAITING_RETRY, DEAD_LETTER, SUCCESS, FAILED, CANCELLED, CANCEL_REQUESTED
    }
}
