package com.workflowplatform.core.processdefinition.repository;

import com.workflowplatform.core.processdefinition.entity.TagMasterEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TagMasterRepository extends JpaRepository<TagMasterEntity, UUID> {

  Optional<TagMasterEntity> findByName(String name);
}
