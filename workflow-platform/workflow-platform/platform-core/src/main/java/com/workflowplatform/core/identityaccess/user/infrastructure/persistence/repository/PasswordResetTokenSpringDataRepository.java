package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.PasswordResetTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface PasswordResetTokenSpringDataRepository extends JpaRepository<PasswordResetTokenJpaEntity, UUID> {}
