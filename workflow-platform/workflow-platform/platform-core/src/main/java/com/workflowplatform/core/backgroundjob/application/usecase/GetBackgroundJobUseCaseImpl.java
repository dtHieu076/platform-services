package com.workflowplatform.core.backgroundjob.application.usecase;

import com.workflowplatform.core.backgroundjob.application.port.in.GetBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.application.port.out.*;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobDetails;
import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJob;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import com.workflowplatform.core.shared.application.error.*;

import java.util.*;

public final class GetBackgroundJobUseCaseImpl implements GetBackgroundJobUseCase {

    private final BackgroundJobRepositoryPort repository;
    private final BackgroundJobProgressPort progress;

    public GetBackgroundJobUseCaseImpl(BackgroundJobRepositoryPort r, BackgroundJobProgressPort p) {
        repository = r;
        progress = p;
    }

    public BackgroundJobDetails getById(UUID id) {
        BackgroundJob j = repository.findById(id)
                .orElseThrow(() -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "Background job not found"));

        Map<String, Object> result = j.result();
        int matched = count(result, "matchedCount"), 
            affected = count(result, "affectedCount"), 
            failed = count(result, "failedCount");

        if (result == null && j.payload().get("instanceIds") instanceof List<?> l)
            matched = l.size();

        int processed = j.progress().processedCount();
        if (BackgroundJobStatus.RUNNING.equals(j.status())) {
            var x = progress.currentProcessedCount(id);
            if (x.isPresent())
                processed = (int) x.getAsLong();
        }

        double percent = matched > 0 ? Math.min(100.0, processed * 100.0 / matched) : 0.0;

        return new BackgroundJobDetails(
                j.id(),
                j.type().value(),
                j.status().value(),
                matched,
                affected,
                failed,
                percent,
                j.errorMessage(),
                j.createdAt(),
                j.startedAt(),
                j.completedAt(),
                result
        );
    }

    private static int count(Map<String, Object> m, String k) {
        return m != null && m.get(k) instanceof Number n ? n.intValue() : 0;
    }
}