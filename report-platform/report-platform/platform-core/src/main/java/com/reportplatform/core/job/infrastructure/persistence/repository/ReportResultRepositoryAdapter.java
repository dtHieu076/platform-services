package com.reportplatform.core.job.infrastructure.persistence.repository;

import com.reportplatform.core.job.application.port.out.ReportResultRepository;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.ReportResult;
import com.reportplatform.core.job.infrastructure.persistence.entity.ReportResultJpaEntity;
import com.reportplatform.core.job.infrastructure.persistence.mapper.ReportResultJpaMapper;

import java.util.Objects;
import java.util.Optional;

public final class ReportResultRepositoryAdapter implements ReportResultRepository {

    private final ReportResultSpringDataRepository springData;

    public ReportResultRepositoryAdapter(ReportResultSpringDataRepository sd) {
        this.springData = Objects.requireNonNull(sd);
    }

    @Override public Optional<ReportResult> findByJobId(JobId jobId) {
        return springData.findByJobId(jobId.value()).map(ReportResultJpaMapper::toDomain);
    }

    @Override
    public ReportResult save(ReportResult result) {
        // 1-1: nếu đã có row cho jobId thì reuse id để update (tránh vi phạm unique constraint).
        ReportResultJpaEntity toSave = ReportResultJpaMapper.toJpa(result);
        springData.findByJobId(result.jobId().value())
                .ifPresent(existing -> toSave.setId(existing.getId()));
        return ReportResultJpaMapper.toDomain(springData.save(toSave));
    }
}
