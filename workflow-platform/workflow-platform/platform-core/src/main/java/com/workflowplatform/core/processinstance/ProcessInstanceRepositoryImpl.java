package com.workflowplatform.core.processinstance;

import com.workflowplatform.core.dashboard.dto.ProcessPerformanceResponse;
import com.workflowplatform.core.processdefinition.ProcessDefinitionEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Default implementation of {@link ProcessInstanceRepositoryCustom}. */
@Repository
@RequiredArgsConstructor
public class ProcessInstanceRepositoryImpl implements ProcessInstanceRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<Object[]> countByProcessDefinitionIdInAndStatus(List<UUID> processDefinitionIds, String status) {
        if (processDefinitionIds == null || processDefinitionIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                "SELECT pi.processDefinitionId, COUNT(pi) FROM ProcessInstanceEntity pi " +
                        "WHERE pi.processDefinitionId IN :ids AND pi.status = :status " +
                        "GROUP BY pi.processDefinitionId",
                Object[].class)
                .setParameter("ids", processDefinitionIds)
                .setParameter("status", status)
                .getResultList();
    }

    @Override
    public List<Object[]> countOpenIncidentsByProcessDefinitionIdIn(List<UUID> processDefinitionIds) {
        if (processDefinitionIds == null || processDefinitionIds.isEmpty()) {
            return List.of();
        }
        return entityManager.createQuery(
                "SELECT pi.processDefinitionId, COUNT(i) FROM ProcessInstanceEntity pi " +
                        "JOIN IncidentEntity i ON i.processInstanceId = pi.id " +
                        "WHERE pi.processDefinitionId IN :ids AND i.status = 'open' " +
                        "GROUP BY pi.processDefinitionId",
                Object[].class)
                .setParameter("ids", processDefinitionIds)
                .getResultList();
    }

    @Override
    public List<Object[]> countByProcessDefinitionIdGroupByStatus(UUID processDefinitionId) {
        return entityManager.createQuery(
                "SELECT pi.status, COUNT(pi) FROM ProcessInstanceEntity pi " +
                        "WHERE pi.processDefinitionId = :id GROUP BY pi.status",
                Object[].class)
                .setParameter("id", processDefinitionId)
                .getResultList();
    }

    @Override
    public int bulkUpdateStatusByProcessDefinitionIdAndStatus(UUID processDefinitionId, String fromStatus,
            String toStatus) {
        Query query = entityManager.createQuery(
                "UPDATE ProcessInstanceEntity pi SET pi.status = :toStatus " +
                        "WHERE pi.processDefinitionId = :id AND pi.status = :fromStatus")
                .setParameter("toStatus", toStatus)
                .setParameter("id", processDefinitionId)
                .setParameter("fromStatus", fromStatus);
        return query.executeUpdate();
    }

    @Override
    public List<String> findDistinctActiveElementIdsForProcessDefinition(UUID processDefinitionId) {
        return entityManager.createQuery(
                "SELECT DISTINCT e.elementId FROM ProcessInstanceElementEntity e " +
                        "WHERE e.state = 'active' AND e.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.processDefinitionId = :id AND pi.status = 'running')",
                String.class)
                .setParameter("id", processDefinitionId)
                .getResultList();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ProcessPerformanceResponse> computeProcessPerformance(UUID environmentId, UUID processDefinitionId,
            Instant from, Instant to) {
        // Step 1: build the aggregation JPQL, optionally scoped to a single process
        // definition
        StringBuilder jpql = new StringBuilder(
                "SELECT pi.processDefinitionId, pd.name, " +
                        "AVG(EXTRACT(EPOCH FROM (pi.endTime - pi.startTime)) * 1000), " +
                        "SUM(CASE WHEN pi.status = 'completed' THEN 1 ELSE 0 END), " +
                        "SUM(CASE WHEN pi.status = 'terminated' THEN 1 ELSE 0 END), " +
                        "COUNT(pi) " +
                        "FROM ProcessInstanceEntity pi JOIN ProcessDefinitionEntity pd ON pd.id = pi.processDefinitionId "
                        +
                        "WHERE pi.environmentId = :environmentId AND pi.startTime BETWEEN :from AND :to AND pi.endTime IS NOT NULL");
        if (processDefinitionId != null) {
            jpql.append(" AND pi.processDefinitionId = :processDefinitionId");
        }
        jpql.append(" GROUP BY pi.processDefinitionId, pd.name");

        var query = entityManager.createQuery(jpql.toString(), Object[].class)
                .setParameter("environmentId", environmentId)
                .setParameter("from", from)
                .setParameter("to", to);
        if (processDefinitionId != null) {
            query.setParameter("processDefinitionId", processDefinitionId);
        }

        // Step 2: Map each aggregated row into the response DTO via no-arg constructor
        // + setters
        List<ProcessPerformanceResponse> results = new ArrayList<>();
        for (Object[] row : query.getResultList()) {
            ProcessPerformanceResponse dto = new ProcessPerformanceResponse();
            dto.setProcessDefinitionId((UUID) row[0]);
            dto.setProcessName((String) row[1]);

            // Convert double value safely to BigDecimal
            dto.setAvgDurationMs(BigDecimal.valueOf(row[2] == null ? 0d : ((Number) row[2]).doubleValue()));

            long completed = ((Number) row[3]).longValue();
            long terminated = ((Number) row[4]).longValue();
            long total = ((Number) row[5]).longValue();
            dto.setSuccessCount(completed);
            dto.setFailureCount(terminated);
            dto.setTotalCount(total);

            // Convert success rate safely to BigDecimal
            dto.setSuccessRate(BigDecimal.valueOf(total == 0 ? 0d : (double) completed / total));
            results.add(dto);
        }
        return results;
    }

    @Override
    public long countForExport(UUID environmentId, UUID processDefinitionId, Instant from, Instant to) {
        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(pi) FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId");
        if (processDefinitionId != null)
            jpql.append(" AND pi.processDefinitionId = :processDefinitionId");
        if (from != null)
            jpql.append(" AND pi.startTime >= :from");
        if (to != null)
            jpql.append(" AND pi.startTime <= :to");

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
            Instant from, Instant to) {
        StringBuilder jpql = new StringBuilder(
                "SELECT pi.id, pi.zeebeProcessInstanceKey, pi.processDefinitionId, pi.businessKey, pi.status, pi.startTime, pi.endTime "
                        +
                        "FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId");
        if (processDefinitionId != null)
            jpql.append(" AND pi.processDefinitionId = :processDefinitionId");
        if (from != null)
            jpql.append(" AND pi.startTime >= :from");
        if (to != null)
            jpql.append(" AND pi.startTime <= :to");

        var query = entityManager.createQuery(jpql.toString(), Object[].class).setParameter("environmentId",
                environmentId);
        if (processDefinitionId != null)
            query.setParameter("processDefinitionId", processDefinitionId);
        if (from != null)
            query.setParameter("from", from);
        if (to != null)
            query.setParameter("to", to);

        // Step 1: flatten each tuple row into a LinkedHashMap so the CSV generator can
        // use it directly
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Object[] row : query.getResultList()) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("instanceId", row[0]);
            map.put("zeebeProcessInstanceKey", row[1]);
            map.put("processDefinitionId", row[2]);
            map.put("businessKey", row[3]);
            map.put("status", row[4]);
            map.put("startTime", row[5]);
            map.put("endTime", row[6]);
            rows.add(map);
        }
        return rows;
    }

    @Override
    public List<UUID> findInstanceIdsForBulkTerminate(UUID environmentId, List<UUID> scopedProcessDefinitionIds,
            List<String> statuses, UUID processDefinitionId, String processKey, String businessKey,
            UUID startedByServiceId, Instant startedAfter, Instant startedBefore, Boolean hasIncident,
            int limit) {

        // Step 1: build the JPQL — only rows still terminatable (excludes
        // completed/terminated)
        StringBuilder jpql = new StringBuilder("SELECT pi.id FROM ProcessInstanceEntity pi ");
        if (processKey != null) {
            jpql.append("JOIN ProcessDefinitionEntity pd ON pd.id = pi.processDefinitionId ");
        }
        jpql.append("WHERE pi.environmentId = :envId ")
                .append("  AND pi.status NOT IN ('completed', 'terminated') ");

        if (scopedProcessDefinitionIds != null) {
            jpql.append("  AND pi.processDefinitionId IN :scopedIds ");
        }
        if (statuses != null && !statuses.isEmpty()) {
            jpql.append("  AND pi.status IN :statuses ");
        }
        if (processDefinitionId != null) {
            jpql.append("  AND pi.processDefinitionId = :processDefinitionId ");
        }
        if (processKey != null) {
            jpql.append("  AND pd.bpmnProcessId = :processKey ");
        }
        if (businessKey != null) {
            jpql.append("  AND pi.businessKey = :businessKey ");
        }
        if (startedByServiceId != null) {
            jpql.append("  AND pi.startedByServiceId = :startedByServiceId ");
        }
        if (startedAfter != null) {
            jpql.append("  AND pi.startTime >= :startedAfter ");
        }
        if (startedBefore != null) {
            jpql.append("  AND pi.startTime <= :startedBefore ");
        }
        if (Boolean.TRUE.equals(hasIncident)) {
            jpql.append("  AND EXISTS (SELECT 1 FROM IncidentEntity i ")
                    .append("             WHERE i.processInstanceId = pi.id AND i.status = 'open') ");
        }

        // Step 2: bind params
        var query = entityManager.createQuery(jpql.toString(), UUID.class)
                .setParameter("envId", environmentId);
        if (scopedProcessDefinitionIds != null) {
            // Empty scope list must yield zero rows without throwing on empty IN clause
            query.setParameter("scopedIds",
                    scopedProcessDefinitionIds.isEmpty() ? List.of(UUID.randomUUID()) : scopedProcessDefinitionIds);
        }
        if (statuses != null && !statuses.isEmpty())
            query.setParameter("statuses", statuses);
        if (processDefinitionId != null)
            query.setParameter("processDefinitionId", processDefinitionId);
        if (processKey != null)
            query.setParameter("processKey", processKey);
        if (businessKey != null)
            query.setParameter("businessKey", businessKey);
        if (startedByServiceId != null)
            query.setParameter("startedByServiceId", startedByServiceId);
        if (startedAfter != null)
            query.setParameter("startedAfter", startedAfter);
        if (startedBefore != null)
            query.setParameter("startedBefore", startedBefore);

        // Step 3: enforce safety cap
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @Override
    public long countForBulkTerminatePreview(UUID environmentId, List<UUID> scopedProcessDefinitionIds,
            List<String> statuses, UUID processDefinitionId, String processKey,
            String businessKey, UUID startedByServiceId, Instant startedAfter,
            Instant startedBefore, Boolean hasIncident, int limit) {

        StringBuilder jpql = new StringBuilder("SELECT COUNT(pi.id) FROM ProcessInstanceEntity pi ");
        if (processKey != null) {
            jpql.append("JOIN ProcessDefinitionEntity pd ON pd.id = pi.processDefinitionId ");
        }
        jpql.append("WHERE pi.environmentId = :envId ")
                .append("  AND pi.status NOT IN ('completed', 'terminated') ");

        if (scopedProcessDefinitionIds != null) {
            jpql.append("  AND pi.processDefinitionId IN :scopedIds ");
        }
        if (statuses != null && !statuses.isEmpty()) {
            jpql.append("  AND pi.status IN :statuses ");
        }
        if (processDefinitionId != null) {
            jpql.append("  AND pi.processDefinitionId = :processDefinitionId ");
        }
        if (processKey != null) {
            jpql.append("  AND pd.bpmnProcessId = :processKey ");
        }
        if (businessKey != null) {
            jpql.append("  AND pi.businessKey = :businessKey ");
        }
        if (startedByServiceId != null) {
            jpql.append("  AND pi.startedByServiceId = :startedByServiceId ");
        }
        if (startedAfter != null) {
            jpql.append("  AND pi.startTime >= :startedAfter ");
        }
        if (startedBefore != null) {
            jpql.append("  AND pi.startTime <= :startedBefore ");
        }
        if (Boolean.TRUE.equals(hasIncident)) {
            jpql.append(
                    "  AND EXISTS (SELECT 1 FROM IncidentEntity i WHERE i.processInstanceId = pi.id AND i.status = 'open') ");
        }

        var query = entityManager.createQuery(jpql.toString(), Long.class)
                .setParameter("envId", environmentId);

        if (scopedProcessDefinitionIds != null) {
            query.setParameter("scopedIds", scopedProcessDefinitionIds.isEmpty()
                    ? List.of(UUID.randomUUID())
                    : scopedProcessDefinitionIds);
        }
        if (statuses != null && !statuses.isEmpty()) {
            query.setParameter("statuses", statuses);
        }
        if (processDefinitionId != null) {
            query.setParameter("processDefinitionId", processDefinitionId);
        }
        if (processKey != null) {
            query.setParameter("processKey", processKey);
        }
        if (businessKey != null) {
            query.setParameter("businessKey", businessKey);
        }
        if (startedByServiceId != null) {
            query.setParameter("startedByServiceId", startedByServiceId);
        }
        if (startedAfter != null) {
            query.setParameter("startedAfter", startedAfter);
        }
        if (startedBefore != null) {
            query.setParameter("startedBefore", startedBefore);
        }

        Long total = query.getSingleResult();
        return total != null ? Math.min(total, limit) : 0L;
    }
}
