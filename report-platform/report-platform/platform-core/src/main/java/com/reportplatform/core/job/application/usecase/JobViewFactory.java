package com.reportplatform.core.job.application.usecase;

import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.application.view.StatusHistoryView;
import com.reportplatform.core.job.domain.model.ReportJob;

final class JobViewFactory {
    private JobViewFactory() {}

    static JobStatusView statusView(ReportJob job) {
        return new JobStatusView(
                job.id().value(),
                job.tenantId().value(),
                job.consumerId(),
                job.definitionSnapshot().definitionId(),
                job.correlationId().value(),
                job.outputFormat(),
                job.channelResolved().channel(),
                job.status(),
                job.lastFailureReason(),
                job.attemptsUsed(),
                job.maxRetryAttempts(),
                job.statusHistory().stream()
                        .map(h -> new StatusHistoryView(h.fromStatus(), h.toStatus(),
                                h.note(), h.changedAt()))
                        .toList(),
                job.submittedAt(),
                job.completedAt()
        );
    }
}
