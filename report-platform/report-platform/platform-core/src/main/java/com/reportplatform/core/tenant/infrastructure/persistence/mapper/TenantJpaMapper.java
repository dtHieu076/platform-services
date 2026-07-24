package com.reportplatform.core.tenant.infrastructure.persistence.mapper;

import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.tenant.domain.model.S3Bucket;
import com.reportplatform.core.tenant.domain.model.Tenant;
import com.reportplatform.core.tenant.domain.model.TenantCode;
import com.reportplatform.core.tenant.domain.model.TenantQuota;
import com.reportplatform.core.tenant.domain.model.TenantStatus;
import com.reportplatform.core.tenant.infrastructure.persistence.entity.TenantJpaEntity;

/**
 * §6 R15: PURE STATIC — không @Component, không state.
 * Chịu trách nhiệm dịch chuyển Tenant domain ↔ TenantJpaEntity.
 */
public final class TenantJpaMapper {

    private TenantJpaMapper() {}

    public static TenantJpaEntity toJpa(Tenant t) {
        TenantJpaEntity e = new TenantJpaEntity();
        e.setId(t.id().value());
        e.setTenantCode(t.tenantCode().value());
        e.setName(t.name());
        e.setDescription(t.description());
        e.setStatus(t.status().name());
        e.setRequestRateLimitPerMin(t.quota().requestRateLimitPerMin());
        e.setMaxConcurrentJobs(t.quota().maxConcurrentJobs());
        e.setMaxJobsPerDay(t.quota().maxJobsPerDay());
        e.setS3Bucket(t.s3Bucket().map(S3Bucket::value).orElse(null));
        return e;
    }

    public static Tenant toDomain(TenantJpaEntity e) {
        return Tenant.reconstitute(
                TenantId.of(e.getId()),
                TenantCode.of(e.getTenantCode()),
                e.getName(),
                e.getDescription(),
                TenantStatus.valueOf(e.getStatus()),
                new TenantQuota(
                        e.getRequestRateLimitPerMin(),
                        e.getMaxConcurrentJobs(),
                        e.getMaxJobsPerDay()
                ),
                e.getS3Bucket() == null ? null : S3Bucket.of(e.getS3Bucket())
        );
    }
}
