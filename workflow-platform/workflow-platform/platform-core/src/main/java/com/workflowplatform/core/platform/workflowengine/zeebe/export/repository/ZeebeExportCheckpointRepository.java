package com.workflowplatform.core.platform.workflowengine.zeebe.export.repository;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportCheckpointEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZeebeExportCheckpointRepository
    extends JpaRepository<ZeebeExportCheckpointEntity, ZeebeExportCheckpointEntity.Id> {

  List<ZeebeExportCheckpointEntity> findAllByOrderByPartitionIdAsc();

  Optional<ZeebeExportCheckpointEntity> findByPartitionIdAndVirtualShardId(
      Integer partitionId, Integer virtualShardId);
}
