package com.reportplatform.core.auditlog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {

       @Query("SELECT a FROM AuditLogEntity a LEFT JOIN FETCH a.tenant WHERE " +
                     "(:tenantId IS NULL OR a.tenant.id = :tenantId) AND " +
                     "(:action IS NULL OR a.action = :action) AND " +
                     "(:actorType IS NULL OR a.actorType = :actorType) AND " +
                     "(cast(:from as Instant) IS NULL OR a.createdAt >= :from) AND " +
                     "(cast(:to as Instant) IS NULL OR a.createdAt <= :to)")
       Page<AuditLogEntity> findWithFilters(
                     @Param("tenantId") UUID tenantId,
                     @Param("action") String action,
                     @Param("actorType") AuditLogEntity.ActorType actorType,
                     @Param("from") Instant from,
                     @Param("to") Instant to,
                     Pageable pageable);
}