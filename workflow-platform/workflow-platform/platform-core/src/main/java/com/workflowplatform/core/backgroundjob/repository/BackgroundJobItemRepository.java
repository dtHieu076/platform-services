package com.workflowplatform.core.backgroundjob.repository;

import com.workflowplatform.core.backgroundjob.entity.BackgroundJobItemEntity;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackgroundJobItemRepository extends JpaRepository<BackgroundJobItemEntity, UUID> {

  Page<BackgroundJobItemEntity> findByJobId(UUID jobId, Pageable pageable);

  Stream<BackgroundJobItemEntity> streamByJobId(UUID jobId);

  List<BackgroundJobItemEntity> findByJobIdOrderByProcessedAtAsc(UUID jobId);
}
