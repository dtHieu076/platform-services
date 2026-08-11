package com.reportplatform.core.tenant.application.usecase;

import com.reportplatform.core.tenant.application.command.CreateTenantCommand;
import com.reportplatform.core.tenant.application.port.in.CreateTenantUseCase;
import com.reportplatform.core.tenant.application.port.out.TenantEventPublisher;
import com.reportplatform.core.tenant.application.port.out.TenantRepository;
import com.reportplatform.core.tenant.application.view.TenantDetailView;
import com.reportplatform.core.tenant.domain.exception.DuplicateTenantCodeException;
import com.reportplatform.core.tenant.domain.model.S3Bucket;
import com.reportplatform.core.tenant.domain.model.Tenant;
import com.reportplatform.core.tenant.domain.model.TenantCode;
import com.reportplatform.core.tenant.domain.model.TenantQuota;

import java.util.Objects;

public final class CreateTenantUseCaseImpl implements CreateTenantUseCase {

    private final TenantRepository repository;
    private final TenantEventPublisher publisher;

    public CreateTenantUseCaseImpl(TenantRepository repository, TenantEventPublisher publisher) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.publisher = Objects.requireNonNull(publisher, "publisher");
    }

    @Override
    public TenantDetailView execute(CreateTenantCommand cmd) {
        Objects.requireNonNull(cmd, "command");

        TenantCode code = TenantCode.of(cmd.tenantCode());
        if (repository.existsByCode(code)) {
            throw new DuplicateTenantCodeException(code);
        }

        TenantQuota quota = resolveQuota(cmd);
        S3Bucket bucket = cmd.s3Bucket() == null ? null : S3Bucket.of(cmd.s3Bucket());
        Tenant tenant = Tenant.create(code, cmd.name(), cmd.description(), quota, bucket);
        Tenant saved = repository.save(tenant);

        publisher.publishAll(saved.pullDomainEvents());

        return TenantViewFactory.detailOf(saved);
    }

    private static TenantQuota resolveQuota(CreateTenantCommand c) {
        boolean allNull = c.requestRateLimitPerMin() == null
                && c.maxConcurrentJobs() == null
                && c.maxJobsPerDay() == null;
        if (allNull) {
            return TenantQuota.defaults();
        }
        TenantQuota d = TenantQuota.defaults();
        int rate = c.requestRateLimitPerMin() != null ? c.requestRateLimitPerMin() : d.requestRateLimitPerMin();
        int concurrent = c.maxConcurrentJobs() != null ? c.maxConcurrentJobs() : d.maxConcurrentJobs();
        int perDay = c.maxJobsPerDay() != null ? c.maxJobsPerDay() : d.maxJobsPerDay();
        return new TenantQuota(rate, concurrent, perDay);
    }
}