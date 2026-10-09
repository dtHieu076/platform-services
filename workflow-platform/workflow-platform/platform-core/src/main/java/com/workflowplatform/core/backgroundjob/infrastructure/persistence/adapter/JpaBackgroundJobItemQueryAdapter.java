package com.workflowplatform.core.backgroundjob.infrastructure.persistence.adapter;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobItemQueryPort;
import com.workflowplatform.core.backgroundjob.application.result.BackgroundJobItemView;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository.BackgroundJobItemSpringDataRepository;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public final class JpaBackgroundJobItemQueryAdapter implements BackgroundJobItemQueryPort {

  private final BackgroundJobItemSpringDataRepository repository;

  public Stream<BackgroundJobItemView> streamByJobId(UUID jobId) {
    return repository
        .streamByJobId(jobId)
        .map(
            e ->
                new BackgroundJobItemView(
                    e.getId(),
                    e.getItemKey(),
                    e.getStatus(),
                    e.getErrorMessage(),
                    e.getProcessedAt()));
  }
}
