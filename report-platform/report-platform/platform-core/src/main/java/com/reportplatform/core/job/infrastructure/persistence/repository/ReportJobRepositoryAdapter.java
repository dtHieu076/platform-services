package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.application.port.out.ReportJobRepository;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.infrastructure.persistence.mapper.ReportJobJpaMapper;

import java.util.Objects;
import java.util.Optional;

public final class ReportJobRepositoryAdapter implements ReportJobRepository {

    private final ReportJobSpringDataRepository springData;

    public ReportJobRepositoryAdapter(ReportJobSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<ReportJob> findById(JobId id) {
        return springData.findById(id.value()).map(ReportJobJpaMapper::toDomain);
    }

    @Override public ReportJob save(ReportJob job) {
        return ReportJobJpaMapper.toDomain(springData.save(ReportJobJpaMapper.toJpa(job)));
    }
}
