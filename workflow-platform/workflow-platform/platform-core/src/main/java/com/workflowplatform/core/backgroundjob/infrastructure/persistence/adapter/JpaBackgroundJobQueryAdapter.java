package com.workflowplatform.core.backgroundjob.infrastructure.persistence.adapter;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobQueryPort;
import com.workflowplatform.core.backgroundjob.application.query.*;
import com.workflowplatform.core.backgroundjob.application.result.*;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.mapper.BackgroundJobJpaMapper;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository.BackgroundJobSpringDataRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaBackgroundJobQueryAdapter implements BackgroundJobQueryPort {

  private final BackgroundJobSpringDataRepository repository;
  private final BackgroundJobJpaMapper mapper;

  public BackgroundJobDetails get(GetBackgroundJobQuery query) {
    var e = repository.findById(query.jobId()).orElseThrow();
    return toDetails(e);
  }

  public BackgroundJobPageView list(ListBackgroundJobsQuery query) {
    var page =
        repository.findAll(
            PageRequest.of(
                Math.max(0, query.page() - 1),
                query.pageSize() <= 0 ? 20 : Math.min(query.pageSize(), 100)));
    var items = page.stream().map(this::toDetails).toList();
    return new BackgroundJobPageView(
        items, page.getTotalElements(), query.page(), query.pageSize());
  }

  private BackgroundJobDetails toDetails(
      com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity
              .BackgroundJobJpaEntity
          e) {
    int processed = e.getProcessedCount() == null ? 0 : e.getProcessedCount();
    double progress =
        e.getMatchedCount() == null || e.getMatchedCount() == 0
            ? 0.0
            : ((double) processed / e.getMatchedCount());
    return new BackgroundJobDetails(
        e.getId(),
        e.getJobType(),
        e.getStatus(),
        n(e.getMatchedCount()),
        n(e.getAffectedCount()),
        n(e.getFailedCount()),
        progress,
        e.getErrorMessage(),
        e.getCreatedAt(),
        e.getStartedAt(),
        e.getCompletedAt(),
        e.getResult() == null ? Map.of() : e.getResult());
  }

  private int n(Integer v) {
    return v == null ? 0 : v;
  }
}
