package com.yourplatform.core.auditlog;

import com.yourplatform.core.auditlog.dto.AuditLogResponse;
import com.yourplatform.core.user.UserEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository implementation for managing administrative audit logs.
 */
@Repository
@RequiredArgsConstructor
public class AuditLogRepositoryImpl implements AuditLogRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public AuditLogResponse toResponse(AuditLogEntity entity) {
        // Step 1: Resolve the actor's display name for user-originated actions
        String actorName = null;
        if (entity.getActorUserId() != null) {
            UserEntity user = entityManager.find(UserEntity.class, entity.getActorUserId());
            actorName = user == null ? null : user.getDisplayName();
        }

        // Step 2: Map plain database fields directly to the response DTO
        AuditLogResponse dto = new AuditLogResponse();
        dto.setId(entity.getId());
        dto.setActorType(entity.getActorType());
        dto.setActorName(actorName);
        dto.setAction(entity.getAction());
        dto.setResourceType(entity.getResourceType());
        dto.setResourceId(entity.getResourceId());
        dto.setResourceName(entity.getResourceName());

        // Step 3: Directly assign before/after state maps to the DTO without
        // deserialization
        dto.setBeforeState(entity.getBeforeState());
        dto.setAfterState(entity.getAfterState());
        dto.setReason(entity.getReason());
        dto.setIpAddress(entity.getIpAddress());

        // Step 4: Convert Instant timestamp to OffsetDateTime with UTC offset
        if (entity.getCreatedAt() != null) {
            dto.setCreatedAt(entity.getCreatedAt().atOffset(ZoneOffset.UTC));
        }

        return dto;
    }

    @Override
    public List<Map<String, Object>> findByResourceTypeAndResourceIdAndAction(String resourceType, String resourceId,
            String action) {
        // Step 1: Query newest-first, joining the actor's display name
        TypedQuery<AuditLogEntity> query = entityManager.createQuery(
                "SELECT a FROM AuditLogEntity a WHERE a.resourceType = :resourceType AND a.resourceId = :resourceId " +
                        "AND a.action = :action ORDER BY a.createdAt ASC",
                AuditLogEntity.class)
                .setParameter("resourceType", resourceType)
                .setParameter("resourceId", resourceId)
                .setParameter("action", action);

        // Step 2: Flatten each entry into a variable-history row shape (old/new value,
        // reason, actor, timestamp)
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AuditLogEntity entity : query.getResultList()) {
            Map<String, Object> before = entity.getBeforeState();
            Map<String, Object> after = entity.getAfterState();
            String actorName = resolveActorName(entity);

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("variableName", after == null ? null : after.get("variableName"));
            row.put("oldValue", before == null ? null : before.get("value"));
            row.put("newValue", after == null ? null : after.get("value"));
            row.put("changeReason", entity.getReason());
            row.put("changedBy", actorName);

            // Step 3: Convert timestamp from Instant to OffsetDateTime before flattening
            if (entity.getCreatedAt() != null) {
                row.put("changedAt", entity.getCreatedAt().atOffset(ZoneOffset.UTC));
            } else {
                row.put("changedAt", null);
            }
            rows.add(row);
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> findByResourceTypeAndResourceIdAndActionNot(String resourceType, String resourceId,
            String excludedAction) {
        // Step 1: Query newest-first, excluding the given action
        TypedQuery<AuditLogEntity> query = entityManager.createQuery(
                "SELECT a FROM AuditLogEntity a WHERE a.resourceType = :resourceType AND a.resourceId = :resourceId " +
                        "AND a.action != :excludedAction ORDER BY a.createdAt ASC",
                AuditLogEntity.class)
                .setParameter("resourceType", resourceType)
                .setParameter("resourceId", resourceId)
                .setParameter("excludedAction", excludedAction);

        // Step 2: Flatten into admin-action history rows with proper UTC offset
        // timestamps
        List<Map<String, Object>> rows = new ArrayList<>();
        for (AuditLogEntity entity : query.getResultList()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("action", entity.getAction());
            row.put("description", entity.getResourceName());
            row.put("performedBy", resolveActorName(entity));

            if (entity.getCreatedAt() != null) {
                row.put("performedAt", entity.getCreatedAt().atOffset(ZoneOffset.UTC));
            } else {
                row.put("performedAt", null);
            }
            row.put("reason", entity.getReason());
            rows.add(row);
        }
        return rows;
    }

    private String resolveActorName(AuditLogEntity entity) {
        // Step 1: Fallback to actor type if actor user id is null
        if (entity.getActorUserId() == null) {
            return entity.getActorType();
        }
        // Step 2: Lookup database user entity to fetch active display name
        UserEntity user = entityManager.find(UserEntity.class, entity.getActorUserId());
        return user == null ? entity.getActorType() : user.getDisplayName();
    }
}