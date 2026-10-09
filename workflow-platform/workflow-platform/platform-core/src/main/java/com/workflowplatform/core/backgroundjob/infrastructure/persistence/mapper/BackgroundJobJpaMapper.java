package com.workflowplatform.core.backgroundjob.infrastructure.persistence.mapper;

import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJob;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity.BackgroundJobJpaEntity;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class BackgroundJobJpaMapper {

  public BackgroundJobJpaEntity toEntity(BackgroundJob job) {
    var e = new BackgroundJobJpaEntity();
    e.setId(job.id());
    e.setJobType(job.type().value());
    e.setStatus(job.status().value());
    e.setPayload(job.payload());
    e.setResult(job.result());
    e.setErrorMessage(job.errorMessage());
    e.setProcessedCount(job.progress().processedCount());
    e.setCreatedBy(job.createdBy());
    e.setCreatedAt(job.createdAt());
    e.setStartedAt(job.startedAt());
    e.setCompletedAt(job.completedAt());
    return e;
  }

  public BackgroundJobDetailsProjection toProjection(BackgroundJobJpaEntity e) {
    return new BackgroundJobDetailsProjection(
        e.getId(),
        e.getJobType(),
        e.getStatus(),
        n(e.getMatchedCount()),
        n(e.getAffectedCount()),
        n(e.getFailedCount()),
        n(e.getProcessedCount()),
        e.getErrorMessage(),
        e.getCreatedAt(),
        e.getStartedAt(),
        e.getCompletedAt(),
        e.getResult());
  }

  private int n(Integer v) {
    return v == null ? 0 : v;
  }

  public record BackgroundJobDetailsProjection(
      UUID id,
      String jobType,
      String status,
      int matchedCount,
      int affectedCount,
      int failedCount,
      int processedCount,
      String errorMessage,
      Instant createdAt,
      Instant startedAt,
      Instant completedAt,
      Map<String, Object> result) {}
}
