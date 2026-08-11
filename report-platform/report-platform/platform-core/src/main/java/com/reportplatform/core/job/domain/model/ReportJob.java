package com.reportplatform.core.job.domain.model;

import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.job.domain.event.ReportJobCancelledEvent;
import com.reportplatform.core.job.domain.event.ReportJobCompletedEvent;
import com.reportplatform.core.job.domain.event.ReportJobCreatedEvent;
import com.reportplatform.core.job.domain.event.ReportJobDeadLetteredEvent;
import com.reportplatform.core.job.domain.event.ReportJobFailedEvent;
import com.reportplatform.core.job.domain.exception.InvalidJobStatusTransitionException;
import com.reportplatform.core.job.domain.exception.JobNotCancellableException;
import com.reportplatform.core.job.domain.exception.JobNotRetryableException;
import com.reportplatform.core.job.domain.service.JobStateMachine;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Aggregate Root — ReportJob.
 * US-012 S2 (Cách A): cờ {@code explicitVersionPin} — Consumer có CHỦ ĐỘNG pin version không.
 * Cờ này phản ánh cách job được TẠO (hành vi submit), nên thuộc ReportJob, KHÔNG nhét vào
 * {@link ReportDefinitionVersionSnapshot} (snapshot chỉ chứa nội dung version).
 */
public final class ReportJob extends AggregateRoot {
    private final JobId id;
    private final TenantId tenantId;
    private final UUID consumerId;
    private final ReportDefinitionVersionSnapshot definitionSnapshot;
    private final boolean explicitVersionPin;
    private final CorrelationId correlationId;
    private final OutputFormat outputFormat;
    private final int maxRetryAttempts;
    private JobStatus status;
    private ChannelResolved channelResolved;
    private String lastFailureReason;
    private final List<JobStatusHistory> statusHistory;
    private final List<RetryAttempt> retryAttempts;
    private final Instant submittedAt;
    private Instant completedAt;

    private ReportJob(JobId id, TenantId tenantId, UUID consumerId,
                      ReportDefinitionVersionSnapshot snapshot, boolean explicitVersionPin,
                      CorrelationId correlationId, OutputFormat outputFormat, int maxRetryAttempts,
                      JobStatus status, ChannelResolved channelResolved, String lastFailureReason,
                      List<JobStatusHistory> statusHistory, List<RetryAttempt> retryAttempts,
                      Instant submittedAt, Instant completedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.consumerId = Objects.requireNonNull(consumerId, "consumerId");
        this.definitionSnapshot = Objects.requireNonNull(snapshot, "definitionSnapshot");
        this.explicitVersionPin = explicitVersionPin;
        this.correlationId = Objects.requireNonNull(correlationId, "correlationId");
        this.outputFormat = Objects.requireNonNull(outputFormat, "outputFormat");
        if (maxRetryAttempts < 0) throw new IllegalArgumentException("maxRetryAttempts >= 0");
        this.maxRetryAttempts = maxRetryAttempts;
        this.status = Objects.requireNonNull(status, "status");
        this.channelResolved = channelResolved;
        this.lastFailureReason = lastFailureReason;
        this.statusHistory = new ArrayList<>(statusHistory);
        this.retryAttempts = new ArrayList<>(retryAttempts);
        this.submittedAt = Objects.requireNonNull(submittedAt, "submittedAt");
        this.completedAt = completedAt;
    }

    /** Tạo job mới (SUBMITTED). explicitVersionPin = Consumer có pin version cụ thể không (US-012 S2). */
    public static ReportJob submit(TenantId tenantId, UUID consumerId,
                                   ReportDefinitionVersionSnapshot snapshot, boolean explicitVersionPin,
                                   CorrelationId correlationId, OutputFormat outputFormat,
                                   ChannelResolved channelResolved, int maxRetryAttempts) {
        Instant now = Instant.now();
        List<JobStatusHistory> history = new ArrayList<>();
        history.add(JobStatusHistory.of(null, JobStatus.SUBMITTED, "job submitted"));
        ReportJob job = new ReportJob(
                JobId.newId(), tenantId, consumerId, snapshot, explicitVersionPin,
                correlationId, outputFormat, maxRetryAttempts, JobStatus.SUBMITTED,
                channelResolved, null, history, new ArrayList<>(), now, null);
        job.registerEvent(ReportJobCreatedEvent.of(
                job.id, tenantId, consumerId, correlationId,
                channelResolved.channel(), snapshot.definitionId()));
        return job;
    }

    public static ReportJob reconstitute(JobId id, TenantId tenantId, UUID consumerId,
                                         ReportDefinitionVersionSnapshot snapshot, boolean explicitVersionPin,
                                         CorrelationId correlationId, OutputFormat outputFormat,
                                         int maxRetryAttempts, JobStatus status,
                                         ChannelResolved channelResolved, String lastFailureReason,
                                         List<JobStatusHistory> statusHistory,
                                         List<RetryAttempt> retryAttempts,
                                         Instant submittedAt, Instant completedAt) {
        return new ReportJob(id, tenantId, consumerId, snapshot, explicitVersionPin,
                correlationId, outputFormat, maxRetryAttempts, status, channelResolved,
                lastFailureReason, statusHistory, retryAttempts, submittedAt, completedAt);
    }

    // ---- State transitions -------------------------------------------------
    public void startResolvingData() { transitionTo(JobStatus.RESOLVING_DATA, "start resolving data"); }
    public void startRendering() { transitionTo(JobStatus.RENDERING, "start rendering"); }
    public void complete() {
        transitionTo(JobStatus.COMPLETED, "render completed");
        this.completedAt = Instant.now();
        registerEvent(ReportJobCompletedEvent.of(this.id, this.tenantId, this.consumerId, this.correlationId));
    }
    public void fail(String reason) {
        transitionTo(JobStatus.FAILED, reason);
        this.lastFailureReason = reason;
        registerEvent(ReportJobFailedEvent.of(this.id, this.tenantId, this.consumerId,
                this.correlationId, reason, retryAttempts.size(), canRetry()));
    }
    public void cancel(String reason) {
        if (!this.status.canCancel()) {
            throw new JobNotCancellableException(this.id, this.status);
        }
        transitionTo(JobStatus.CANCELLED, reason == null ? "cancelled" : reason);
        registerEvent(ReportJobCancelledEvent.of(this.id, this.tenantId, this.correlationId));
    }
    public void retry() {
        if (!this.status.canRetry()) {
            throw new JobNotRetryableException(this.id, this.status, "status not FAILED");
        }
        if (!canRetry()) {
            throw new JobNotRetryableException(this.id, this.status, "max attempts reached");
        }
        int nextAttempt = retryAttempts.size() + 1;
        retryAttempts.add(RetryAttempt.of(nextAttempt, this.lastFailureReason));
        transitionTo(JobStatus.RESOLVING_DATA, "retry attempt #" + nextAttempt);
    }
    public void deadLetter() {
        if (this.status != JobStatus.FAILED) {
            throw new InvalidJobStatusTransitionException(this.id, this.status, JobStatus.DEAD_LETTER);
        }
        transitionTo(JobStatus.DEAD_LETTER, "moved to dead letter");
        registerEvent(ReportJobDeadLetteredEvent.of(this.id, this.tenantId,
                this.lastFailureReason, retryAttempts.size()));
    }

    // ---- Query helpers -----------------------------------------------------
    public boolean canRetry() { return retryAttempts.size() < maxRetryAttempts; }
    public int attemptsUsed() { return retryAttempts.size(); }

    // ---- Internal ----------------------------------------------------------
    private void transitionTo(JobStatus next, String note) {
        if (!JobStateMachine.isValidTransition(this.status, next)) {
            throw new InvalidJobStatusTransitionException(this.id, this.status, next);
        }
        JobStatus prev = this.status;
        this.status = next;
        this.statusHistory.add(JobStatusHistory.of(prev, next, note));
    }

    // ---- Getters -----------------------------------------------------------
    public JobId id() { return id; }
    public TenantId tenantId() { return tenantId; }
    public UUID consumerId() { return consumerId; }
    public ReportDefinitionVersionSnapshot definitionSnapshot() { return definitionSnapshot; }
    public boolean explicitVersionPin() { return explicitVersionPin; }
    public CorrelationId correlationId() { return correlationId; }
    public OutputFormat outputFormat() { return outputFormat; }
    public int maxRetryAttempts() { return maxRetryAttempts; }
    public JobStatus status() { return status; }
    public ChannelResolved channelResolved() { return channelResolved; }
    public String lastFailureReason() { return lastFailureReason; }
    public List<JobStatusHistory> statusHistory() { return Collections.unmodifiableList(statusHistory); }
    public List<RetryAttempt> retryAttempts() { return Collections.unmodifiableList(retryAttempts); }
    public Instant submittedAt() { return submittedAt; }
    public Instant completedAt() { return completedAt; }
}
