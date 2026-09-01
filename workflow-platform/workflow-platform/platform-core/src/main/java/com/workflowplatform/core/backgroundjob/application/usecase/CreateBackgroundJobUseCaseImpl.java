package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobCreationRepository;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobReceipt;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import java.util.Objects;

public final class CreateBackgroundJobUseCaseImpl implements CreateBackgroundJobUseCase {
    private final BackgroundJobCreationRepository repository;

    public CreateBackgroundJobUseCaseImpl(BackgroundJobCreationRepository repository) {
        this.repository = Objects.requireNonNull(repository);
    }

    @Override
    public BackgroundJobReceipt create(CreateBackgroundJobCommand command) {
        return new BackgroundJobReceipt(
                repository.createQueued(command),
                BackgroundJobStatus.QUEUED);
    }
}
