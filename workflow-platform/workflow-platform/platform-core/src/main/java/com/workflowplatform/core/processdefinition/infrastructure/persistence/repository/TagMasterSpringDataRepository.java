package com.workflowplatform.core.processdefinition.infrastructure.persistence.repository;

import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.TagMasterJpaEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagMasterSpringDataRepository extends JpaRepository<TagMasterJpaEntity, UUID> {
  Optional<TagMasterJpaEntity> findByName(String name);
}
