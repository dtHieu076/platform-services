package com.workflowplatform.core.backgroundjob.infrastructure.persistence.mapper;

import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJobItem;
import com.workflowplatform.core.backgroundjob.domain.valueobject.*;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity.BackgroundJobItemJpaEntity;
import org.springframework.stereotype.Component;

@Component
public final class BackgroundJobItemJpaMapper {

  public BackgroundJobItemJpaEntity toEntity(BackgroundJobItem item) {
    var e = new BackgroundJobItemJpaEntity();
    e.setId(item.id().value());
    e.setJobId(item.jobId().value());
    e.setItemKey(item.itemKey().value());
    e.setStatus(item.status().value());
    e.setErrorMessage(item.errorMessage() == null ? null : item.errorMessage().value());
    e.setProcessedAt(item.processedAt());
    return e;
  }

  public BackgroundJobItem toDomain(BackgroundJobItemJpaEntity e) {
    return new BackgroundJobItem(
        BackgroundJobItemId.of(e.getId()),
        BackgroundJobId.of(e.getJobId()),
        JobItemKey.of(e.getItemKey()),
        new BackgroundJobItemStatus(e.getStatus()),
        JobErrorMessage.of(e.getErrorMessage()),
        e.getProcessedAt());
  }
}
