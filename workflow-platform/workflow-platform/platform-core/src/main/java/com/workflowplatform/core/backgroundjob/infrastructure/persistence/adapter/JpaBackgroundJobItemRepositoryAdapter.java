package com.workflowplatform.core.backgroundjob.infrastructure.persistence.adapter;

import com.workflowplatform.core.backgroundjob.application.port.out.BackgroundJobItemRepositoryPort;
import com.workflowplatform.core.backgroundjob.domain.model.BackgroundJobItem;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.mapper.BackgroundJobItemJpaMapper;
import com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository.BackgroundJobItemSpringDataRepository;
import java.util.*;

public final class JpaBackgroundJobItemRepositoryAdapter implements BackgroundJobItemRepositoryPort {
    private final BackgroundJobItemSpringDataRepository repository; private final BackgroundJobItemJpaMapper mapper;
    public JpaBackgroundJobItemRepositoryAdapter(BackgroundJobItemSpringDataRepository repository, BackgroundJobItemJpaMapper mapper){this.repository=repository;this.mapper=mapper;}
    public BackgroundJobItem save(BackgroundJobItem item){return mapper.toDomain(repository.save(mapper.toEntity(item)));}
    public List<BackgroundJobItem> findByJobId(UUID jobId){return repository.findByJobIdOrderByProcessedAtAsc(jobId).stream().map(mapper::toDomain).toList();}
}
