package com.workflowplatform.core.backgroundjob.application.port.in;

import com.workflowplatform.core.backgroundjob.application.result.ClaimedBackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface BackgroundJobLifecycleUseCase {
    Optional<ClaimedBackgroundJob> claimNext(BackgroundJobType type);

    default void complete(UUID id, Map<String, Object> result) {
        complete(id, result, null);
    }

    void complete(UUID id, Map<String, Object> result, Integer processedCount);

    void fail(UUID id, String errorMessage);
}
