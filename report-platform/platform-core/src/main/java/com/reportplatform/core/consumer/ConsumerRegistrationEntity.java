package com.reportplatform.core.consumer;

import com.reportplatform.core.common.base.BaseEntity;
import com.reportplatform.core.tenant.TenantEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "consumer_registration")
public class ConsumerRegistrationEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private TenantEntity tenant;

    @Column(name = "api_key_hash", length = 255, nullable = false)
    private String apiKeyHash;

    @Column(name = "api_key_prefix", length = 12, nullable = false)
    private String apiKeyPrefix;

    @Column(name = "request_rate_limit_per_min", nullable = false)
    private Integer requestRateLimitPerMin;

    @Column(name = "max_concurrent_jobs", nullable = false)
    private Integer maxConcurrentJobs;

    @Column(name = "max_jobs_per_day", nullable = false)
    private Integer maxJobsPerDay;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private ConsumerStatus status;

    public enum ConsumerStatus {
        ACTIVE, REVOKED
    }
}
