package com.workflowplatform.core.backgroundjob.application.port.out;

import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import java.util.UUID;

public interface BackgroundJobCreationRepository {
    UUID createQueued(CreateBackgroundJobCommand command);
}
