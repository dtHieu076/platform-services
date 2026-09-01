package com.workflowplatform.core.backgroundjob.application.port.in;

import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobDetails;
import java.util.UUID;

public interface GetBackgroundJobUseCase{
    BackgroundJobDetails getById(UUID id);
}
