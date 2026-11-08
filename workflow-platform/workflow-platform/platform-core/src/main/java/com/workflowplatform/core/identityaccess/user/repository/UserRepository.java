package com.workflowplatform.core.identityaccess.user.repository;

import com.workflowplatform.core.identityaccess.user.entity.UserEntity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository
        extends JpaRepository<UserEntity, UUID>, JpaSpecificationExecutor<UserEntity> {

    boolean existsByEmail(String email);

    Optional<UserEntity> findByEmail(String email);

    @Query("""
            SELECT u FROM UserEntity u
            WHERE u.id IN (
                SELECT m.userId FROM OrganizationMemberEntity m
                WHERE m.organizationId = :orgId AND m.status = 'active'
            )
            """)
    Page<UserEntity> findAllByOrganization(
            @Param("orgId") UUID organizationId, Pageable pageable);
}
