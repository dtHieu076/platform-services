package com.yourplatform.core.incident;

import com.yourplatform.core.incident.dto.IncidentDetailResponse;
import com.yourplatform.core.incident.dto.IncidentListItemResponse;
import com.yourplatform.core.processdefinition.ProcessDefinitionEntity;
import com.yourplatform.core.processinstance.ProcessInstanceElementEntity;
import com.yourplatform.core.processinstance.ProcessInstanceEntity;
import com.yourplatform.core.topic.TopicEntity;
import com.yourplatform.core.user.UserEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Repository implementation for managing administrative incident actions.
 */
@Repository
@RequiredArgsConstructor
public class IncidentRepositoryImpl implements IncidentRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<IncidentEntity> findByIdAndEnvironmentId(UUID id, UUID environmentId) {
        // Step 1: Query and locate incident matching the ID and environment context
        TypedQuery<IncidentEntity> query = entityManager.createQuery(
                "SELECT i FROM IncidentEntity i WHERE i.id = :id AND i.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId)",
                IncidentEntity.class)
                .setParameter("id", id).setParameter("environmentId", environmentId);
        return query.getResultStream().findFirst();
    }

    @Override
    public IncidentListItemResponse toListItemResponse(IncidentEntity entity) {
        // Step 1: Load and resolve related entities to fetch names and context
        ProcessInstanceEntity pi = entityManager.find(ProcessInstanceEntity.class, entity.getProcessInstanceId());
        ProcessDefinitionEntity pd = pi == null ? null
                : entityManager.find(ProcessDefinitionEntity.class, pi.getProcessDefinitionId());
        TopicEntity topic = entity.getTopicId() == null ? null
                : entityManager.find(TopicEntity.class, entity.getTopicId());
        String elementName = resolveElementName(entity.getElementInstanceKey());
        UserEntity resolver = entity.getResolvedBy() == null ? null
                : entityManager.find(UserEntity.class, entity.getResolvedBy());

        // Step 2: Construct response DTO and map plain fields
        IncidentListItemResponse dto = new IncidentListItemResponse();
        dto.setId(entity.getId());
        dto.setZeebeIncidentKey(entity.getZeebeIncidentKey());
        dto.setProcessInstanceId(entity.getProcessInstanceId());
        dto.setProcessKey(pd == null ? null : pd.getBpmnProcessId());
        dto.setProcessName(pd == null ? null : pd.getName());
        dto.setTopicName(topic == null ? null : topic.getName());
        dto.setElementName(elementName);
        dto.setIncidentType(entity.getIncidentType());
        dto.setIncidentMessage(entity.getIncidentMessage());
        dto.setStatus(entity.getStatus());
        dto.setRetryAttempts(entity.getRetryAttempts());

        // Step 3: Convert Instant timestamp fields safely to OffsetDateTime
        dto.setLastRetryAt(entity.getLastRetryAt() != null ? entity.getLastRetryAt().atOffset(ZoneOffset.UTC) : null);
        dto.setResolvedAt(entity.getResolvedAt() != null ? entity.getResolvedAt().atOffset(ZoneOffset.UTC) : null);

        dto.setResolvedByName(resolver == null ? null : resolver.getDisplayName());
        dto.setResolutionNote(entity.getResolutionNote());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    @Override
    public IncidentDetailResponse toDetailResponse(IncidentEntity entity) {
        // Step 1: Load related context objects for incident detail compiling
        ProcessInstanceEntity pi = entityManager.find(ProcessInstanceEntity.class, entity.getProcessInstanceId());
        ProcessDefinitionEntity pd = pi == null ? null
                : entityManager.find(ProcessDefinitionEntity.class, pi.getProcessDefinitionId());
        TopicEntity topic = entity.getTopicId() == null ? null
                : entityManager.find(TopicEntity.class, entity.getTopicId());
        UserEntity resolver = entity.getResolvedBy() == null ? null
                : entityManager.find(UserEntity.class, entity.getResolvedBy());

        // Step 2: Build detailed response payload
        IncidentDetailResponse dto = new IncidentDetailResponse();
        dto.setId(entity.getId());
        dto.setZeebeIncidentKey(entity.getZeebeIncidentKey());
        dto.setProcessInstanceId(entity.getProcessInstanceId());
        dto.setProcessKey(pd == null ? null : pd.getBpmnProcessId());
        dto.setTopicName(topic == null ? null : topic.getName());
        dto.setElementInstanceKey(entity.getElementInstanceKey());
        dto.setIncidentType(entity.getIncidentType());
        dto.setIncidentMessage(entity.getIncidentMessage());
        dto.setStatus(entity.getStatus());
        dto.setRetryAttempts(entity.getRetryAttempts());

        // Step 3: Map Instant timestamps to OffsetDateTime payload fields
        dto.setLastRetryAt(entity.getLastRetryAt() != null ? entity.getLastRetryAt().atOffset(ZoneOffset.UTC) : null);
        dto.setResolvedAt(entity.getResolvedAt() != null ? entity.getResolvedAt().atOffset(ZoneOffset.UTC) : null);

        dto.setResolvedByName(resolver == null ? null : resolver.getDisplayName());
        dto.setResolutionNote(entity.getResolutionNote());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    @Override
    public List<UUID> findInstanceIdsByProcessDefinitionIdIn(List<UUID> processDefinitionIds) {
        // Step 1: Query all process instance IDs associated with process definitions
        if (processDefinitionIds == null || processDefinitionIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                "SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.processDefinitionId IN :ids", UUID.class)
                .setParameter("ids", processDefinitionIds)
                .getResultList();
    }

    @Override
    public List<UUID> findDistinctProcessInstanceIdsByStatus(String status) {
        // Step 2: Query unique process instance IDs matching a specific status
        return entityManager.createQuery(
                "SELECT DISTINCT i.processInstanceId FROM IncidentEntity i WHERE i.status = :status", UUID.class)
                .setParameter("status", status)
                .getResultList();
    }

    @Override
    public List<Object[]> countOpenByProcessInstanceIdIn(List<UUID> processInstanceIds) {
        // Step 3: Query counts of currently open incidents for specified instance list
        if (processInstanceIds == null || processInstanceIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                "SELECT i.processInstanceId, COUNT(i) FROM IncidentEntity i " +
                        "WHERE i.processInstanceId IN :ids AND i.status = 'open' GROUP BY i.processInstanceId",
                Object[].class)
                .setParameter("ids", processInstanceIds)
                .getResultList();
    }

    @Override
    public int bulkResolveOpenByProcessInstanceId(UUID processInstanceId, String resolutionNote) {
        // Step 1: Build update statement to bulk-resolve active incidents of a
        // terminated instance
        Query query = entityManager.createQuery(
                "UPDATE IncidentEntity i SET i.status = 'resolved', i.resolvedAt = :now, i.resolutionNote = :note " +
                        "WHERE i.processInstanceId = :id AND i.status = 'open'")
                .setParameter("now", Instant.now())
                .setParameter("note", resolutionNote)
                .setParameter("id", processInstanceId);
        return query.executeUpdate();
    }

    @Override
    public UUID resolveProcessDefinitionId(UUID processInstanceId) {
        // Step 2: Retrieve the parent process definition ID for an instance
        ProcessInstanceEntity pi = entityManager.find(ProcessInstanceEntity.class, processInstanceId);
        return pi == null ? null : pi.getProcessDefinitionId();
    }

    @Override
    public long countOpenByEnvironmentId(UUID environmentId) {
        // Step 3: Count total open incidents in a specific environment
        return entityManager.createQuery(
                "SELECT COUNT(i) FROM IncidentEntity i WHERE i.status = 'open' AND i.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId)",
                Long.class)
                .setParameter("environmentId", environmentId)
                .getSingleResult();
    }

    @Override
    public List<Object[]> findTopFailingProcesses(UUID environmentId, int limit) {
        // Step 4: Retrieve process definitions ranked by active incident counts
        return entityManager.createQuery(
                "SELECT pd.id, pd.name, COUNT(i) FROM IncidentEntity i " +
                        "JOIN ProcessInstanceEntity pi ON pi.id = i.processInstanceId " +
                        "JOIN ProcessDefinitionEntity pd ON pd.id = pi.processDefinitionId " +
                        "WHERE i.status = 'open' AND pi.environmentId = :environmentId " +
                        "GROUP BY pd.id, pd.name ORDER BY COUNT(i) DESC",
                Object[].class)
                .setParameter("environmentId", environmentId)
                .setMaxResults(limit)
                .getResultList();
    }

    @Override
    public long countOpenByServicePermittedTopics(UUID serviceId) {
        // Step 5: Count open incidents linked to a service's permitted topics
        return entityManager.createQuery(
                "SELECT COUNT(i) FROM IncidentEntity i WHERE i.status = 'open' AND i.topicId IN " +
                        "(SELECT stp.topicId FROM ServiceTopicPermissionEntity stp WHERE stp.serviceId = :serviceId AND stp.revokedAt IS NULL)",
                Long.class)
                .setParameter("serviceId", serviceId)
                .getSingleResult();
    }

    @Override
    public long countForExport(UUID environmentId, UUID processDefinitionId, OffsetDateTime from, OffsetDateTime to) {
        // Step 6: Count total incidents matching query parameters for export scope
        // evaluation
        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(i) FROM IncidentEntity i WHERE i.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId" +
                        (processDefinitionId != null ? " AND pi.processDefinitionId = :processDefinitionId" : "")
                        + ")");
        if (from != null)
            jpql.append(" AND i.createdAt >= :from");
        if (to != null)
            jpql.append(" AND i.createdAt <= :to");

        var query = entityManager.createQuery(jpql.toString(), Long.class).setParameter("environmentId", environmentId);
        if (processDefinitionId != null)
            query.setParameter("processDefinitionId", processDefinitionId);
        if (from != null)
            query.setParameter("from", from);
        if (to != null)
            query.setParameter("to", to);
        return query.getSingleResult();
    }

    @Override
    public List<Map<String, Object>> fetchRowsForExport(UUID environmentId, UUID processDefinitionId,
            OffsetDateTime from, OffsetDateTime to) {
        // Step 7: Retrieve structured incident logs directly formatted for tabular data
        // serialization
        StringBuilder jpql = new StringBuilder(
                "SELECT i.id, i.zeebeIncidentKey, i.processInstanceId, i.incidentType, i.status, i.retryAttempts, i.createdAt "
                        +
                        "FROM IncidentEntity i WHERE i.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId" +
                        (processDefinitionId != null ? " AND pi.processDefinitionId = :processDefinitionId" : "")
                        + ")");
        if (from != null)
            jpql.append(" AND i.createdAt >= :from");
        if (to != null)
            jpql.append(" AND i.createdAt <= :to");

        var query = entityManager.createQuery(jpql.toString(), Object[].class).setParameter("environmentId",
                environmentId);
        if (processDefinitionId != null)
            query.setParameter("processDefinitionId", processDefinitionId);
        if (from != null)
            query.setParameter("from", from);
        if (to != null)
            query.setParameter("to", to);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object[] row : query.getResultList()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("incidentId", row[0]);
            map.put("zeebeIncidentKey", row[1]);
            map.put("processInstanceId", row[2]);
            map.put("incidentType", row[3]);
            map.put("status", row[4]);
            map.put("retryAttempts", row[5]);
            map.put("createdAt", row[6]);
            rows.add(map);
        }
        return rows;
    }

    private String resolveElementName(Long elementInstanceKey) {
        // Step 1: Map raw element instance key back to its matching name string
        if (elementInstanceKey == null)
            return null;
        TypedQuery<ProcessInstanceElementEntity> query = entityManager.createQuery(
                "SELECT e FROM ProcessInstanceElementEntity e WHERE e.elementInstanceKey = :key",
                ProcessInstanceElementEntity.class)
                .setParameter("key", elementInstanceKey);
        return query.getResultStream().findFirst().map(ProcessInstanceElementEntity::getElementName).orElse(null);
    }
}