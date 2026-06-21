package com.reportplatform.core.incomingdata;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.job.entity.ReportJobEntity;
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
@Table(name = "incoming_data", uniqueConstraints = @UniqueConstraint(name = "uk_incoming_data_tenant_correlation", columnNames = {
        "tenant_id", "correlation_id" }))
public class IncomingDataEntity extends BaseEntity {

    @Column(name = "correlation_id", length = 128, nullable = false)
    private String correlationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "report_code", length = 128, nullable = false)
    private String reportCode;

    @Column(name = "payload", columnDefinition = "JSONB", nullable = false)
    @JdbcTypeCode(SqlTypes.JSON)
    private String payload;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claimed_by_job_id")
    private ReportJobEntity claimedByJob;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}