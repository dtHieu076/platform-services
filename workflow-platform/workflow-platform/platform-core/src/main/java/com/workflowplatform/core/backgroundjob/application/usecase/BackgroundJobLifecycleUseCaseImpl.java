package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.port.in.BackgroundJobLifecycleUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobRepositoryPort;
import com.workflowplatform.core.backgroundjob.application.result.ClaimedBackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import com.workflowplatform.core.shared.domain.model.DomainResult;

import java.time.Clock;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class BackgroundJobLifecycleUseCaseImpl implements BackgroundJobLifecycleUseCase {

    private final BackgroundJobRepositoryPort repository;
    private final Clock clock;

    public BackgroundJobLifecycleUseCaseImpl(
            BackgroundJobRepositoryPort repository,
            Clock clock
    ) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public Optional<ClaimedBackgroundJob> claimNext(BackgroundJobType type) {
        return repository.claimNextQueued(type)
                .map(job -> new ClaimedBackgroundJob(
                        job.id(),
                        job.type(),
                        job.payload(),
                        job.createdBy()
                ));
    }

    @Override
    public void complete(UUID id, Map<String, Object> result, Integer processedCount) {
        BackgroundJob job = repository.findById(id).orElseThrow();
        DomainResult<BackgroundJob> domainResult = job.complete(result, processedCount, clock.instant());
        repository.save(domainResult.state());
    }

    @Override
    public void fail(UUID id, String errorMessage) {
        BackgroundJob job = repository.findById(id).orElseThrow();
        DomainResult<BackgroundJob> domainResult = job.fail(errorMessage, clock.instant());
        repository.save(domainResult.state());
    }
}