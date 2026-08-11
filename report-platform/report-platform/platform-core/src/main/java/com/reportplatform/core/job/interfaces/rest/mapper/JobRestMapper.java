package com.reportplatform.core.job.interfaces.rest.mapper;

import com.reportplatform.core.job.application.command.SubmitReportCommand;
import com.reportplatform.core.job.application.view.DeadLetterView;
import com.reportplatform.core.job.application.view.DownloadUrlView;
import com.reportplatform.core.job.application.view.JobStatusView;
import com.reportplatform.core.job.application.view.JobSummaryView;
import com.reportplatform.core.job.application.view.SubmitResultView;
import com.reportplatform.core.job.interfaces.rest.dto.request.SubmitReportRequest;
import com.reportplatform.core.job.interfaces.rest.dto.response.DeadLetterResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.DownloadUrlResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.JobStatusResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.JobSummaryResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.StatusHistoryResponse;
import com.reportplatform.core.job.interfaces.rest.dto.response.SubmitResultResponse;

public final class JobRestMapper {
    private JobRestMapper() {}

    public static SubmitReportCommand toCommand(SubmitReportRequest r) {
        return new SubmitReportCommand(
                r.tenantId(),
                r.consumerId(),
                r.definitionId(),
                r.correlationId(),
                r.outputFormat(),
                r.channelOverride(),
                r.version());
    }

    public static SubmitResultResponse toResponse(SubmitResultView v) {
        return new SubmitResultResponse(v.jobId(), v.channel(), v.status(), v.downloadUrl());
    }

    public static JobStatusResponse toResponse(JobStatusView v) {
        return new JobStatusResponse(
                v.jobId(), v.tenantId(), v.consumerId(), v.definitionId(),
                v.correlationId(), v.outputFormat(), v.channel(),
                v.status(), v.lastFailureReason(),
                v.attemptsUsed(), v.maxRetryAttempts(),
                v.history().stream()
                        .map(h -> new StatusHistoryResponse(h.fromStatus(), h.toStatus(),
                                h.note(), h.changedAt()))
                        .toList(),
                v.submittedAt(), v.completedAt());
    }

    public static JobSummaryResponse toResponse(JobSummaryView v) {
        return new JobSummaryResponse(
                v.jobId(), v.tenantId(), v.consumerId(), v.definitionId(),
                v.correlationId(), v.channel(), v.status(),
                v.submittedAt(), v.completedAt());
    }

    public static DownloadUrlResponse toResponse(DownloadUrlView v) {
        return new DownloadUrlResponse(v.jobId(), v.url(), v.contentType(), v.sizeBytes(), v.urlExpiresAt());
    }

    public static DeadLetterResponse toResponse(DeadLetterView v) {
        return new DeadLetterResponse(v.id(), v.jobId(), v.tenantId(),
                v.lastFailureReason(), v.totalAttempts(), v.resolved(), v.deadLetteredAt());
    }
}
