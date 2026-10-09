package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobCreationRepository;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobReceipt;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class CreateBackgroundJobHandler implements CreateBackgroundJobUseCase {
    private final BackgroundJobCreationRepository repository;

    @Override
    public BackgroundJobReceipt create(CreateBackgroundJobCommand command) {
        return new BackgroundJobReceipt(
                repository.createQueued(command),
                BackgroundJobStatus.QUEUED);
    }
}
