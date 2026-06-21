package com.reportplatform.core.auditlog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {

    @Query("SELECT a FROM AuditLogEntity a WHERE " +
           "(:tenantId IS NULL OR a.tenant.id = :tenantId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:actorType IS NULL OR a.actorType = :actorType) AND " +
           "(:from IS NULL OR a.createdAt >= :from) AND " +
           "(:to IS NULL OR a.createdAt <= :to)")
    Page<AuditLogEntity> findWithFilters(
            @Param("tenantId") UUID tenantId,
            @Param("action") String action,
            @Param("actorType") AuditLogEntity.ActorType actorType,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}
