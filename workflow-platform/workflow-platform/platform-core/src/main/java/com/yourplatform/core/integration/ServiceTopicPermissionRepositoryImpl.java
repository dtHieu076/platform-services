package com.yourplatform.core.integration;

import com.yourplatform.core.topic.TopicEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Default implementation of {@link ServiceTopicPermissionRepositoryCustom}. */
@Repository
@RequiredArgsConstructor
public class ServiceTopicPermissionRepositoryImpl implements ServiceTopicPermissionRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public boolean existsActivePermissionForProcess(UUID serviceId, UUID processDefinitionId) {
        // Step 1: a service may start a process if it holds at least one active permission
        // for any topic referenced by that process's deployed BPMN (via the jobs shadow table history)
        // or, more directly for start authorization, via service_process_permissions if configured.
        Long count = entityManager.createQuery(
                        "SELECT COUNT(spp) FROM ServiceProcessPermissionEntity spp " +
                                "WHERE spp.serviceId = :serviceId AND spp.processDefinitionId = :processDefinitionId " +
                                "AND spp.revokedAt IS NULL", Long.class)
                .setParameter("serviceId", serviceId)
                .setParameter("processDefinitionId", processDefinitionId)
                .getSingleResult();
        return count != null && count > 0;
    }

    @Override
    public int revokeByServiceIdAndTopicIdIn(UUID serviceId, List<UUID> topicIds, OffsetDateTime revokedAt) {
        if (topicIds == null || topicIds.isEmpty()) {
            return 0;
        }
        Query query = entityManager.createQuery(
                        "UPDATE ServiceTopicPermissionEntity p SET p.revokedAt = :revokedAt " +
                                "WHERE p.serviceId = :serviceId AND p.topicId IN :topicIds AND p.revokedAt IS NULL")
                .setParameter("revokedAt", revokedAt)
                .setParameter("serviceId", serviceId)
                .setParameter("topicIds", topicIds);
        return query.executeUpdate();
    }

    @Override
    public List<Map<String, Object>> findActiveTopicSummaries(UUID serviceId) {
        // Step 1: fetch active topic ids for the service
        List<UUID> topicIds = entityManager.createQuery(
                        "SELECT p.topicId FROM ServiceTopicPermissionEntity p WHERE p.serviceId = :serviceId AND p.revokedAt IS NULL",
                        UUID.class)
                .setParameter("serviceId", serviceId)
                .getResultList();
        if (topicIds.isEmpty()) {
            return List.of();
        }

        // Step 2: resolve names and build summary maps
        List<TopicEntity> topics = entityManager.createQuery(
                        "SELECT t FROM TopicEntity t WHERE t.id IN :ids", TopicEntity.class)
                .setParameter("ids", topicIds)
                .getResultList();

        return topics.stream().map(t -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("topicId", t.getId());
            map.put("topicName", t.getName());
            return map;
        }).toList();
    }
}
