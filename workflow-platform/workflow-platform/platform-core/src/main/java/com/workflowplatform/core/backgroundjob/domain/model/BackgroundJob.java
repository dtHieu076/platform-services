package com.workflowplatform.core.backgroundjob.domain.model;

import com.workflowplatform.core.backgroundjob.domain.event.BackgroundJobCancelledEvent;
import com.workflowplatform.core.backgroundjob.domain.event.BackgroundJobCompletedEvent;
import com.workflowplatform.core.backgroundjob.domain.event.BackgroundJobFailedEvent;
import com.workflowplatform.core.backgroundjob.domain.event.BackgroundJobRunningEvent;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobStatus;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.domain.valueobject.JobProgress;
import com.workflowplatform.core.shared.domain.event.DomainEventMetadata;
import com.workflowplatform.core.shared.domain.model.DomainResult;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class BackgroundJob {
    private static final String EVENT_SOURCE = "backgroundjob";

    private final UUID id;
    private final BackgroundJobType type;
    private final BackgroundJobStatus status;
    private final Map<String, Object> payload;
    private final Map<String, Object> result;
    private final String errorMessage;
    private final JobProgress progress;
    private final UUID createdBy;
    private final Instant createdAt;
    private final Instant startedAt;
    private final Instant completedAt;

    private BackgroundJob(
            UUID id,
            BackgroundJobType type,
            BackgroundJobStatus status,
            Map<String, Object> payload,
            Map<String, Object> result,
            String errorMessage,
            JobProgress progress,
            UUID createdBy,
            Instant createdAt,
            Instant startedAt,
            Instant completedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        this.status = Objects.requireNonNull(status, "status");
        this.payload = immutable(payload);
        this.result = result == null ? null : immutable(result);
        this.errorMessage = errorMessage;
        this.progress = Objects.requireNonNull(progress, "progress");
        this.createdBy = createdBy;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.startedAt = startedAt;
        this.completedAt = completedAt;
    }

    private static Map<String, Object> immutable(Map<String, Object> source) {
        Objects.requireNonNull(source, "source");
        return Collections.unmodifiableMap(new LinkedHashMap<>(source));
    }

    public static BackgroundJob reconstitute(
            UUID id,
            BackgroundJobType type,
            BackgroundJobStatus status,
            Map<String, Object> payload,
            Map<String, Object> result,
            String error,
            int processed,
            UUID by,
            Instant created,
            Instant started,
            Instant completed) {
        return new BackgroundJob(
                id, type, status, payload, result, error, new JobProgress(processed),
                by, created, started, completed);
    }

    public DomainResult<BackgroundJob> start(Instant at) {
        require(BackgroundJobStatus.QUEUED, "Only queued jobs can start");
        BackgroundJob next = copy(BackgroundJobStatus.RUNNING, result, null, progress, at, null);
        return DomainResult.of(
                next,
                new BackgroundJobRunningEvent(id, metadata(at)));
    }

    public DomainResult<BackgroundJob> complete(
            Map<String, Object> completedResult,
            Integer processedCount,
            Instant at) {
        require(BackgroundJobStatus.RUNNING, "Only running jobs can complete");
        JobProgress finalProgress = processedCount == null ? progress : new JobProgress(processedCount);
        BackgroundJob next = copy(
                BackgroundJobStatus.COMPLETED,
                completedResult,
                null,
                finalProgress,
                startedAt,
                at);
        return DomainResult.of(
                next,
                new BackgroundJobCompletedEvent(id, metadata(at)));
    }

    public DomainResult<BackgroundJob> fail(String error, Instant at) {
        require(BackgroundJobStatus.RUNNING, "Only running jobs can fail");
        Objects.requireNonNull(error, "error");
        BackgroundJob next = copy(BackgroundJobStatus.FAILED, result, error, progress, startedAt, at);
        return DomainResult.of(
                next,
                new BackgroundJobFailedEvent(id, error, metadata(at)));
    }

    public DomainResult<BackgroundJob> cancel(Instant at) {
        require(BackgroundJobStatus.QUEUED, "Only queued jobs can be cancelled");
        BackgroundJob next = copy(
                BackgroundJobStatus.CANCELLED, result, errorMessage, progress, startedAt, at);
        return DomainResult.of(
                next,
                new BackgroundJobCancelledEvent(id, null, metadata(at)));
    }

    private DomainEventMetadata metadata(Instant at) {
        return DomainEventMetadata.of(Objects.requireNonNull(at, "at"), EVENT_SOURCE);
    }

    private void require(BackgroundJobStatus expected, String message) {
        if (!expected.equals(status)) {
            throw new IllegalStateException(message);
        }
    }

    private BackgroundJob copy(
            BackgroundJobStatus newStatus,
            Map<String, Object> newResult,
            String newError,
            JobProgress newProgress,
            Instant newStartedAt,
            Instant newCompletedAt) {
        return new BackgroundJob(
                id, type, newStatus, payload, newResult, newError, newProgress,
                createdBy, createdAt, newStartedAt, newCompletedAt);
    }

    public UUID id() { return id; }
    public BackgroundJobType type() { return type; }
    public BackgroundJobStatus status() { return status; }
    public Map<String, Object> payload() { return payload; }
    public Map<String, Object> result() { return result; }
    public String errorMessage() { return errorMessage; }
    public JobProgress progress() { return progress; }
    public UUID createdBy() { return createdBy; }
    public Instant createdAt() { return createdAt; }
    public Instant startedAt() { return startedAt; }
    public Instant completedAt() { return completedAt; }
}