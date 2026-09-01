package com.workflowplatform.core.backgroundjob.infrastructure.persistence.adapter;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobCreationRepository;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity.BackgroundJobJpaEntity;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository.BackgroundJobSpringDataRepository;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import java.util.UUID;

public final class JpaBackgroundJobCreationRepositoryAdapter implements BackgroundJobCreationRepository {
    private final BackgroundJobSpringDataRepository repository;
    public JpaBackgroundJobCreationRepositoryAdapter(BackgroundJobSpringDataRepository repository){this.repository=repository;}
    public UUID createQueued(CreateBackgroundJobCommand command){
        var e = new BackgroundJobJpaEntity();
        e.setId(UUID.randomUUID()); e.setJobType(command.jobType().value()); e.setStatus(BackgroundJobStatus.QUEUED.value()); e.setPayload(command.payload()); e.setCreatedBy(command.createdBy()); e.setCreatedAt(command.createdAt()); e.setProcessedCount(0); e.setAffectedCount(0); e.setFailedCount(0); e.setMatchedCount(0);
        return repository.save(e).getId();
    }
}
