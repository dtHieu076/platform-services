package com.reportplatform.core.tenant.infrastructure.persistence.entity;

import com.reportplatform.core.platform.persistence.BaseJpaEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * §6 R7: chỉ nằm trong ..infrastructure.persistence.entity.. — CẤM ở domain.
 * KHÔNG chứa business method — chỉ mapping cột.
 */
@Entity
@Table(name = "tenant")
@Getter
@Setter
@NoArgsConstructor
public class TenantJpaEntity extends BaseJpaEntity {

    @Column(name = "tenant_code", nullable = false, unique = true, length = 32, updatable = false)
    private String tenantCode;

    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @Column(name = "status", nullable = false, length = 16)
    private String status;

    @Column(name = "request_rate_limit_per_min", nullable = false)
    private Integer requestRateLimitPerMin;

    @Column(name = "max_concurrent_jobs", nullable = false)
    private Integer maxConcurrentJobs;

    @Column(name = "max_jobs_per_day", nullable = false)
    private Integer maxJobsPerDay;

    @Column(name = "s3_bucket", length = 255)
    private String s3Bucket;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}