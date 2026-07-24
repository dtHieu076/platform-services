package com.workflowplatform.core.infrastructure.sync.handler;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Helper để lookup UUID từ Zeebe key.
 * Tránh duplicate query trong nhiều handler.
 */
@Component
public class ProcessInstanceLookup {

    @PersistenceContext
    private EntityManager em;

    public Optional<UUID> findProcessInstanceIdByZeebeKey(long zeebeKey) {
        List<UUID> results = em.createQuery(
                        "SELECT pi.id FROM ProcessInstanceEntity pi " +
                        "WHERE pi.zeebeProcessInstanceKey = :key",
                        UUID.class)
                .setParameter("key", zeebeKey)
                .getResultList();
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public Optional<UUID> findTopicIdByName(String topicName) {
        if (topicName == null || topicName.isBlank()) return Optional.empty();
        List<UUID> results = em.createQuery(
                        "SELECT t.id FROM TopicEntity t WHERE t.name = :name",
                        UUID.class)
                .setParameter("name", topicName)
                .getResultList();
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public Optional<UUID> findProcessDefinitionIdByBpmnId(String bpmnProcessId) {
        if (bpmnProcessId == null || bpmnProcessId.isBlank()) return Optional.empty();
        List<UUID> results = em.createQuery(
                        "SELECT pd.id FROM ProcessDefinitionEntity pd " +
                        "WHERE pd.bpmnProcessId = :bpmnProcessId AND pd.archivedAt IS NULL",
                        UUID.class)
                .setParameter("bpmnProcessId", bpmnProcessId)
                .getResultList();
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    public Optional<UUID> findDefaultEnvironmentId() {
        List<UUID> results = em.createNativeQuery(
                        "SELECT id FROM environments WHERE code = 'default' LIMIT 1")
                .getResultList();
        if (results.isEmpty()) return Optional.empty();
        Object raw = results.get(0);
        return raw instanceof UUID ? Optional.of((UUID) raw) : Optional.empty();
    }

    /**
     * Lookup job info (id + topicId) từ zeebeJobKey.
     * Return Object[] {jobId, topicId} hoặc null nếu không tìm thấy.
     */
    public Object[] findJobInfoByZeebeKey(long zeebeJobKey) {
        List<Object[]> results = em.createQuery(
                        "SELECT j.id, j.topicId FROM JobEntity j " +
                        "WHERE j.zeebeJobKey = :key",
                        Object[].class)
                .setParameter("key", zeebeJobKey)
                .getResultList();
        return results.isEmpty() ? null : results.get(0);
    }
}
