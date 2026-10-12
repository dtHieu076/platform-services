package com.workflowplatform.core.identityaccess.user.repository;

import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface UserRepository
    extends JpaRepository<UserEntity, UUID>, JpaSpecificationExecutor<UserEntity> {

  boolean existsByEmail(String email);

  Optional<UserEntity> findByEmail(String email);
}
