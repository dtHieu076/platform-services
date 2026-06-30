// Path: report-platform/platform-core/src/main/java/com/reportplatform/core/tenant/TenantEntity.java

package com.reportplatform.core.tenant;

import com.reportplatform.core.common.base.BaseEntity;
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
@Table(name = "tenant")
public class TenantEntity extends BaseEntity {

    @Column(name = "tenant_code", length = 64, nullable = false, unique = true)
    private String tenantCode;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "status", length = 16, nullable = false)
    @Enumerated(EnumType.STRING)
    private TenantStatus status;

    @Column(name = "request_rate_limit_per_min", nullable = false)
    private Integer requestRateLimitPerMin;

    @Column(name = "s3_bucket", length = 255)
    private String s3Bucket;

    @Column(name = "max_concurrent_jobs", nullable = false)
    private Integer maxConcurrentJobs;

    @Column(name = "max_jobs_per_day", nullable = false)
    private Integer maxJobsPerDay;

    public enum TenantStatus {
        ACTIVE, SUSPENDED, DEACTIVATED
    }
}