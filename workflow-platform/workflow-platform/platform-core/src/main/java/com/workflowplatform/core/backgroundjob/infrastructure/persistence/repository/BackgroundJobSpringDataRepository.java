package com.workflowplatform.core.backgroundjob.infrastructure.persistence.repository;

import com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity.BackgroundJobJpaEntity;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.*;
import java.util.*;

public interface BackgroundJobSpringDataRepository extends JpaRepository<BackgroundJobJpaEntity, UUID>, JpaSpecificationExecutor<BackgroundJobJpaEntity> {
    List<BackgroundJobJpaEntity> findByJobTypeAndStatusOrderByCreatedAtAsc(String jobType, String status);
    Page<BackgroundJobJpaEntity> findByStatus(String status, Pageable pageable);
    Page<BackgroundJobJpaEntity> findByJobType(String jobType, Pageable pageable);
}
