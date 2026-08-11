package com.reportplatform.core.job.infrastructure.persistence.mapper;

import com.reportplatform.core.shared.domain.vo.CorrelationId;
import com.reportplatform.core.shared.domain.vo.TenantId;
import com.reportplatform.core.job.domain.model.ChannelResolved;
import com.reportplatform.core.job.domain.model.JobChannel;
import com.reportplatform.core.job.domain.model.JobId;
import com.reportplatform.core.job.domain.model.JobStatus;
import com.reportplatform.core.job.domain.model.JobStatusHistory;
import com.reportplatform.core.job.domain.model.OutputFormat;
import com.reportplatform.core.job.domain.model.ReportDefinitionVersionSnapshot;
import com.reportplatform.core.job.domain.model.ReportJob;
import com.reportplatform.core.job.domain.model.RetryAttempt;
import com.reportplatform.core.job.infrastructure.persistence.entity.JobStatusHistoryJpaEntity;
import com.reportplatform.core.job.infrastructure.persistence.entity.ReportJobJpaEntity;
import com.reportplatform.core.job.infrastructure.persistence.entity.RetryAttemptJpaEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class ReportJobJpaMapper {
    private ReportJobJpaMapper() {}

    public static ReportJobJpaEntity toJpa(ReportJob job) {
        ReportJobJpaEntity e = new ReportJobJpaEntity();
        e.setId(job.id().value());
        e.setTenantId(job.tenantId().value());
        e.setConsumerId(job.consumerId());
        ReportDefinitionVersionSnapshot snap = job.definitionSnapshot();
        e.setDefinitionId(snap.definitionId());
        e.setVersionId(snap.versionId());
        e.setVersionNumber(snap.versionNumber());
        e.setTemplateId(snap.templateId());
        e.setTemplateChecksum(snap.templateChecksum());
        e.setExplicitVersionPin(job.explicitVersionPin());
        e.setCorrelationId(job.correlationId().value());
        e.setOutputFormat(job.outputFormat().name());
        e.setChannel(job.channelResolved().channel().name());
        e.setChannelReason(job.channelResolved().reason());
        e.setStatus(job.status().name());
        e.setLastFailureReason(job.lastFailureReason());
        e.setMaxRetryAttempts(job.maxRetryAttempts());
        e.setSubmittedAt(job.submittedAt());
        e.setCompletedAt(job.completedAt());
        List<JobStatusHistoryJpaEntity> hist = new ArrayList<>();
        List<JobStatusHistory> srcHist = job.statusHistory();
        for (int i = 0; i < srcHist.size(); i++) {
            JobStatusHistory h = srcHist.get(i);
            JobStatusHistoryJpaEntity he = new JobStatusHistoryJpaEntity();
            he.setId(UUID.randomUUID());
            he.setJob(e);
            he.setOrderIndex(i);
            he.setFromStatus(h.fromStatus() == null ? null : h.fromStatus().name());
            he.setToStatus(h.toStatus().name());
            he.setNote(h.note());
            he.setChangedAt(h.changedAt());
            hist.add(he);
        }
        e.getStatusHistory().clear();
        e.getStatusHistory().addAll(hist);
        List<RetryAttemptJpaEntity> retries = new ArrayList<>();
        for (RetryAttempt r : job.retryAttempts()) {
            RetryAttemptJpaEntity re = new RetryAttemptJpaEntity();
            re.setId(UUID.randomUUID());
            re.setJob(e);
            re.setAttemptNumber(r.attemptNumber());
            re.setFailureReason(r.failureReason());
            re.setAttemptedAt(r.attemptedAt());
            retries.add(re);
        }
        e.getRetryAttempts().clear();
        e.getRetryAttempts().addAll(retries);
        return e;
    }

    public static ReportJob toDomain(ReportJobJpaEntity e) {
        ReportDefinitionVersionSnapshot snapshot = new ReportDefinitionVersionSnapshot(
                e.getDefinitionId(), e.getVersionId(), e.getVersionNumber(),
                e.getTemplateId(), e.getTemplateChecksum());
        List<JobStatusHistory> history = e.getStatusHistory().stream()
                .map(he -> new JobStatusHistory(
                        he.getFromStatus() == null ? null : JobStatus.valueOf(he.getFromStatus()),
                        JobStatus.valueOf(he.getToStatus()),
                        he.getNote(),
                        he.getChangedAt()))
                .toList();
        List<RetryAttempt> retries = e.getRetryAttempts().stream()
                .map(re -> new RetryAttempt(re.getAttemptNumber(), re.getFailureReason(),
                        re.getAttemptedAt()))
                .toList();
        ChannelResolved channelResolved = ChannelResolved.of(
                JobChannel.valueOf(e.getChannel()),
                e.getChannelReason() == null ? "" : e.getChannelReason());
        return ReportJob.reconstitute(
                JobId.of(e.getId()),
                TenantId.of(e.getTenantId()),
                e.getConsumerId(),
                snapshot,
                Boolean.TRUE.equals(e.getExplicitVersionPin()),
                CorrelationId.of(e.getCorrelationId()),
                OutputFormat.valueOf(e.getOutputFormat()),
                e.getMaxRetryAttempts(),
                JobStatus.valueOf(e.getStatus()),
                channelResolved,
                e.getLastFailureReason(),
                new ArrayList<>(history),
                new ArrayList<>(retries),
                e.getSubmittedAt(),
                e.getCompletedAt()
        );
    }
}
