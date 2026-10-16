package com.workflowplatform.core.platform.workflowengine.zeebe.export.repository;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportDeadLetterEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZeebeExportDeadLetterRepository
    extends JpaRepository<ZeebeExportDeadLetterEntity, UUID> {

  List<ZeebeExportDeadLetterEntity> findByResolvedAtIsNullOrderByFailedAtDesc(Pageable pageable);

  long countByResolvedAtIsNull();
}
