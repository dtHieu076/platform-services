package com.workflowplatform.core.integration.repository;

import com.workflowplatform.core.integration.entity.ServiceTopicPermissionEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ServiceTopicPermissionRepository
    extends JpaRepository<ServiceTopicPermissionEntity, UUID>,
        JpaSpecificationExecutor<ServiceTopicPermissionEntity> {

  List<ServiceTopicPermissionEntity> findByServiceIdAndRevokedAtIsNull(UUID serviceId);

  Optional<ServiceTopicPermissionEntity> findByServiceIdAndTopicIdAndRevokedAtIsNull(
      UUID serviceId, UUID topicId);

  Optional<ServiceTopicPermissionEntity> findByIdAndServiceIdAndRevokedAtIsNull(
      UUID id, UUID serviceId);

  List<ServiceTopicPermissionEntity> findByServiceIdAndTopicIdOrderByGrantedAtDesc(
      UUID serviceId, UUID topicId);

  void deleteByServiceId(UUID serviceId);
}
