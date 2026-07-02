package com.yourplatform.core.job;

import com.yourplatform.core.dashboard.dto.ServicePerformanceResponse;
import com.yourplatform.core.incident.IncidentEntity;
import com.yourplatform.core.integration.ServiceEntity;
import com.yourplatform.core.integration.ServiceRepository;
import com.yourplatform.core.job.dto.JobResponse;
import com.yourplatform.core.processdefinition.ProcessDefinitionEntity;
import com.yourplatform.core.processinstance.ProcessInstanceEntity;
import com.yourplatform.core.topic.TopicEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Default implementation of {@link JobRepositoryCustom}.
 */
@Repository
@RequiredArgsConstructor
public class JobRepositoryImpl implements JobRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public JobResponse toResponse(JobEntity entity) {
        // Step 1: Resolve display names by looking up related entities
        String topicName = entity.getTopicId() == null ? null
                : entityManager.find(TopicEntity.class, entity.getTopicId()) instanceof TopicEntity t ? t.getName()
                        : null;
        String lockedByServiceName = entity.getLockedByServiceId() == null ? null
                : entityManager.find(ServiceEntity.class, entity.getLockedByServiceId()) instanceof ServiceEntity s
                        ? s.getDisplayName()
                        : null;

        String processKey = null;
        String businessKey = null;
        UUID processInstanceUuid = entity.getProcessInstanceId();
        if (processInstanceUuid != null) {
            ProcessInstanceEntity pi = entityManager.find(ProcessInstanceEntity.class, processInstanceUuid);
            if (pi != null) {
                businessKey = pi.getBusinessKey();
                ProcessDefinitionEntity pd = entityManager.find(ProcessDefinitionEntity.class,
                        pi.getProcessDefinitionId());
                processKey = pd == null ? null : pd.getBpmnProcessId();
            }
        }

        // Step 2: Build the response DTO
        JobResponse dto = new JobResponse();
        dto.setId(entity.getId());
        dto.setZeebeJobKey(entity.getZeebeJobKey());
        dto.setTopicName(topicName);
        dto.setProcessInstanceId(processInstanceUuid);
        dto.setProcessKey(processKey);
        dto.setBusinessKey(businessKey);
        dto.setElementId(entity.getActivityId());
        dto.setElementName(entity.getActivityName());
        dto.setStatus(entity.getStatus());
        dto.setLockedByServiceName(lockedByServiceName);

        // Convert Instant fields to OffsetDateTime for DTO compatibility
        dto.setLockExpiryTime(
                entity.getLockExpiryTime() != null ? entity.getLockExpiryTime().atOffset(ZoneOffset.UTC) : null);

        dto.setRetryCount(entity.getRetryCount());
        dto.setRetryRemaining(entity.getRetryRemaining());
        dto.setProcessingDurationMs(entity.getProcessingDurationMs());
        dto.setErrorMessage(entity.getErrorMessage());
        dto.setCreatedAt(entity.getCreatedAt());

        // Convert Instant fields to OffsetDateTime for DTO compatibility
        dto.setCompletedAt(entity.getCompletedAt() != null ? entity.getCompletedAt().atOffset(ZoneOffset.UTC) : null);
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
    public int bulkFailPendingAndLockedByProcessInstanceId(UUID processInstanceId) {
        // Step 1: Execute bulk update statement to fail active jobs of a terminated
        // instance
        Query query = entityManager.createQuery(
                "UPDATE JobEntity j SET j.status = 'failed' " +
                        "WHERE j.processInstanceId = :id AND j.status IN ('pending', 'locked')")
                .setParameter("id", processInstanceId);
        return query.executeUpdate();
    }

    @Override
    public ServiceStatsProjection computeServiceStats(UUID serviceId, OffsetDateTime from, OffsetDateTime to) {
        // Step 1: Pull the raw aggregates in a single query
        Object[] row = (Object[]) entityManager.createQuery(
                "SELECT COUNT(j), " +
                        "SUM(CASE WHEN j.status = 'completed' THEN 1 ELSE 0 END), " +
                        "SUM(CASE WHEN j.status = 'failed' THEN 1 ELSE 0 END), " +
                        "AVG(j.processingDurationMs) " +
                        "FROM JobEntity j WHERE j.lockedByServiceId = :serviceId " +
                        "AND j.completedAt BETWEEN :from AND :to")
                .setParameter("serviceId", serviceId).setParameter("from", from).setParameter("to", to)
                .getSingleResult();

        long total = row[0] == null ? 0 : ((Number) row[0]).longValue();
        long success = row[1] == null ? 0 : ((Number) row[1]).longValue();
        long failure = row[2] == null ? 0 : ((Number) row[2]).longValue();
        double avgMs = row[3] == null ? 0d : ((Number) row[3]).doubleValue();
        double successRate = total == 0 ? 0d : (double) success / total;

        // Step 2: Compute p95 latency via an ordered list
        @SuppressWarnings("unchecked")
        List<Integer> durations = entityManager.createQuery(
                "SELECT j.processingDurationMs FROM JobEntity j WHERE j.lockedByServiceId = :serviceId " +
                        "AND j.completedAt BETWEEN :from AND :to AND j.processingDurationMs IS NOT NULL ORDER BY j.processingDurationMs ASC")
                .setParameter("serviceId", serviceId).setParameter("from", from).setParameter("to", to)
                .getResultList();
        double p95 = durations.isEmpty() ? 0d : durations.get((int) Math.ceil(durations.size() * 0.95) - 1);

        return new ServiceStatsProjection(total, success, failure, successRate, avgMs, p95);
    }

    @Override
    public double computeThroughputPerMinute(UUID environmentId, OffsetDateTime since) {
        // Step 1: Count completed jobs since the given timestamp for this environment
        Long completedCount = entityManager.createQuery(
                "SELECT COUNT(j) FROM JobEntity j WHERE j.completedAt >= :since AND j.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId)",
                Long.class)
                .setParameter("since", since).setParameter("environmentId", environmentId)
                .getSingleResult();

        // Step 2: Normalize to a per-minute rate over the elapsed window
        double minutes = Math.max(1d, java.time.Duration.between(since, OffsetDateTime.now()).toSeconds() / 60d);
        return completedCount / minutes;
    }

    @Override
    public List<ServicePerformanceResponse> computeServicePerformance(UUID environmentId, OffsetDateTime from,
            OffsetDateTime to) {
        // Step 1: Aggregate per-service throughput/error-rate/latency joined through
        // process_instances for env scoping
        List<Object[]> rows = entityManager.createQuery(
                "SELECT s.id, s.displayName, COUNT(j), " +
                        "SUM(CASE WHEN j.status = 'failed' THEN 1 ELSE 0 END), AVG(j.processingDurationMs) " +
                        "FROM JobEntity j JOIN ServiceEntity s ON s.id = j.lockedByServiceId " +
                        "WHERE j.processInstanceId IN (SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId) "
                        +
                        "AND j.createdAt BETWEEN :from AND :to " +
                        "GROUP BY s.id, s.displayName",
                Object[].class)
                .setParameter("environmentId", environmentId).setParameter("from", from).setParameter("to", to)
                .getResultList();

        // Step 2: Map each row into the response DTO, converting primitive values to
        // BigDecimal
        List<ServicePerformanceResponse> results = new ArrayList<>();
        for (Object[] row : rows) {
            ServicePerformanceResponse dto = new ServicePerformanceResponse();
            dto.setServiceId((UUID) row[0]);
            dto.setServiceName((String) row[1]);
            long total = ((Number) row[2]).longValue();
            long failed = row[3] == null ? 0 : ((Number) row[3]).longValue();

            dto.setThroughput(BigDecimal.valueOf(total));
            dto.setErrorRate(BigDecimal.valueOf(total == 0 ? 0d : (double) failed / total));
            dto.setAvgResponseTimeMs(BigDecimal.valueOf(row[4] == null ? 0d : ((Number) row[4]).doubleValue()));

            results.add(dto);
        }
        return results;
    }

    @Override
    public long countForExport(UUID environmentId, UUID processDefinitionId, OffsetDateTime from, OffsetDateTime to) {
        // Step 1: Count total jobs matching query parameters for export scope
        // evaluation
        StringBuilder jpql = new StringBuilder(
                "SELECT COUNT(j) FROM JobEntity j WHERE j.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId" +
                        (processDefinitionId != null ? " AND pi.processDefinitionId = :processDefinitionId" : "")
                        + ")");
        if (from != null)
            jpql.append(" AND j.createdAt >= :from");
        if (to != null)
            jpql.append(" AND j.createdAt <= :to");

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
        // Step 2: Retrieve structured job records directly formatted for tabular data
        // serialization
        StringBuilder jpql = new StringBuilder(
                "SELECT j.id, j.zeebeJobKey, j.processInstanceId, j.activityId, j.status, j.retryCount, j.createdAt, j.completedAt "
                        +
                        "FROM JobEntity j WHERE j.processInstanceId IN " +
                        "(SELECT pi.id FROM ProcessInstanceEntity pi WHERE pi.environmentId = :environmentId" +
                        (processDefinitionId != null ? " AND pi.processDefinitionId = :processDefinitionId" : "")
                        + ")");
        if (from != null)
            jpql.append(" AND j.createdAt >= :from");
        if (to != null)
            jpql.append(" AND j.createdAt <= :to");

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
            map.put("jobId", row[0]);
            map.put("zeebeJobKey", row[1]);
            map.put("processInstanceId", row[2]);
            map.put("elementId", row[3]);
            map.put("status", row[4]);
            map.put("retryCount", row[5]);
            map.put("createdAt", row[6]);
            map.put("completedAt", row[7]);
            rows.add(map);
        }
        return rows;
    }

    @Override
    public Map<String, Object> toRelatedJobDto(JobEntity entity) {
        // Step 1: Build a compact summary map matching the API spec's "related_job"
        // object shape
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("jobId", entity.getId());
        map.put("zeebeJobKey", entity.getZeebeJobKey());
        map.put("status", entity.getStatus());
        map.put("retryRemaining", entity.getRetryRemaining());
        map.put("errorMessage", entity.getErrorMessage());
        map.put("errorDetails", entity.getErrorDetails());
        return map;
    }

    @Override
    public IncidentEntity preSeedIncidentForFailedJob(IncidentEntity incident) {
        // Step 1: Persist directly via EntityManager
        incident.setCreatedAt(OffsetDateTime.now());
        incident.setUpdatedAt(OffsetDateTime.now());
        entityManager.persist(incident);
        return incident;
    }
}