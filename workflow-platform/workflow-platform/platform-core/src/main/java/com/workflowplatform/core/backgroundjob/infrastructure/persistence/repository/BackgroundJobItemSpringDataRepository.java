package com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository;

import com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity.BackgroundJobItemJpaEntity;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import java.util.*;
import java.util.stream.Stream;

public interface BackgroundJobItemSpringDataRepository extends JpaRepository<BackgroundJobItemJpaEntity, UUID> {
    Page<BackgroundJobItemJpaEntity> findByJobId(UUID jobId, Pageable pageable);
    Stream<BackgroundJobItemJpaEntity> streamByJobId(UUID jobId);
    java.util.List<BackgroundJobItemJpaEntity> findByJobIdOrderByProcessedAtAsc(UUID jobId);
}
