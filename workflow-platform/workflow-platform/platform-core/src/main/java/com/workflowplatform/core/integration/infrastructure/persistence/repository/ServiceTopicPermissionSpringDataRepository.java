package com.workflowplatform.core.integration.infrastructure.persistence.repository;

import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceTopicPermissionJpaEntity;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceTopicPermissionSpringDataRepository
    extends JpaRepository<ServiceTopicPermissionJpaEntity, UUID> {
  List<ServiceTopicPermissionJpaEntity> findByServiceIdAndRevokedAtIsNull(UUID serviceId);

  Optional<ServiceTopicPermissionJpaEntity> findByServiceIdAndTopicIdAndRevokedAtIsNull(
      UUID serviceId, UUID topicId);

  Optional<ServiceTopicPermissionJpaEntity> findByIdAndServiceIdAndRevokedAtIsNull(
      UUID id, UUID serviceId);

  List<ServiceTopicPermissionJpaEntity> findByServiceIdAndTopicIdOrderByGrantedAtDesc(
      UUID serviceId, UUID topicId);

  void deleteByServiceId(UUID serviceId);
}
