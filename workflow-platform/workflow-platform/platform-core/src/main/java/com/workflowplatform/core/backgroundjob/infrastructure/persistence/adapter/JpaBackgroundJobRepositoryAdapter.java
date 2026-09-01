package com.workflowplatform.core.backgroundjob.infrastructure.persistence.adapter;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobRepositoryPort;
import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity.BackgroundJobJpaEntity;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository.BackgroundJobSpringDataRepository;
import com.workflowplatform.core.shared.domain.model.DomainResult;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class JpaBackgroundJobRepositoryAdapter implements BackgroundJobRepositoryPort {

    private final BackgroundJobSpringDataRepository repository;
    private final Clock clock;

    public JpaBackgroundJobRepositoryAdapter(
            BackgroundJobSpringDataRepository repository,
            Clock clock
    ) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Optional<BackgroundJob> findById(UUID id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public BackgroundJob save(BackgroundJob job) {
        BackgroundJobJpaEntity entity = toEntity(job);
        BackgroundJobJpaEntity saved = repository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<BackgroundJob> claimNextQueued(BackgroundJobType type) {
        return repository.findByJobTypeAndStatusOrderByCreatedAtAsc(type.value(), BackgroundJobStatus.QUEUED.value())
                .stream()
                .findFirst()
                .map(entity -> {
                    BackgroundJob job = toDomain(entity);
                    DomainResult<BackgroundJob> started = job.start(clock.instant());
                    BackgroundJob runningJob = started.state();
                    repository.save(toEntity(runningJob));
                    return runningJob;
                });
    }

    @Override
    public List<BackgroundJob> findByTypeAndStatus(BackgroundJobType type, BackgroundJobStatus status) {
        return repository.findByJobTypeAndStatusOrderByCreatedAtAsc(type.value(), status.value())
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private BackgroundJob toDomain(BackgroundJobJpaEntity entity) {
        return BackgroundJob.reconstitute(
                entity.getId(),
                new BackgroundJobType(entity.getJobType()),
                new BackgroundJobStatus(entity.getStatus()),
                entity.getPayload() == null ? Map.of() : entity.getPayload(),
                entity.getResult(),
                entity.getErrorMessage(),
                entity.getProcessedCount() == null ? 0 : entity.getProcessedCount(),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getStartedAt(),
                entity.getCompletedAt()
        );
    }

    private BackgroundJobJpaEntity toEntity(BackgroundJob job) {
        BackgroundJobJpaEntity entity = new BackgroundJobJpaEntity();
        entity.setId(job.id());
        entity.setJobType(job.type().value());
        entity.setStatus(job.status().value());
        entity.setPayload(job.payload());
        entity.setResult(job.result());
        entity.setErrorMessage(job.errorMessage());
        entity.setProcessedCount(job.progress().processedCount());
        entity.setCreatedBy(job.createdBy());
        entity.setCreatedAt(job.createdAt());
        entity.setStartedAt(job.startedAt());
        entity.setCompletedAt(job.completedAt());
        return entity;
    }
}