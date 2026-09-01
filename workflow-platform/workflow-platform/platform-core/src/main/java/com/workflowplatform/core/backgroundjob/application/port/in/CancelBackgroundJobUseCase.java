package com.workflowplatform.core.backgroundjob.application.port.in;

import java.util.UUID;

public interface CancelBackgroundJobUseCase{
    void cancel(UUID id);
}
