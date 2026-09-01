package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository;

import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface UserSpringDataRepository extends JpaRepository<UserJpaEntity, UUID>, JpaSpecificationExecutor<UserJpaEntity> {
    boolean existsByEmail(String email);
    Optional<UserJpaEntity> findByEmail(String email);
}
