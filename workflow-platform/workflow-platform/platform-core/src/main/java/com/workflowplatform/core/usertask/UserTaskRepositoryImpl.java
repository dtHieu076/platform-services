package com.workflowplatform.core.usertask;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class UserTaskRepositoryImpl implements UserTaskRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @SuppressWarnings("unchecked")
    public Page<UserTaskEntity> searchUserTasks(
            UUID environmentId, String assignee, String candidateGroup,
            List<String> states, UUID processInstanceId, String bpmnProcessId,
            String bpmnElementId, Pageable pageable) {

        // Step 1: Initialize SQL builder for dynamic query execution.
        StringBuilder sql = new StringBuilder("SELECT u.* FROM user_tasks u WHERE u.environment_id = :envId");
        StringBuilder countSql = new StringBuilder("SELECT COUNT(*) FROM user_tasks u WHERE u.environment_id = :envId");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("envId", environmentId);

        // Step 2: Apply nullable filters dynamically.
        if (assignee != null) {
            sql.append(" AND u.assignee = :assignee");
            countSql.append(" AND u.assignee = :assignee");
            params.put("assignee", assignee);
        }
        if (candidateGroup != null) {
            // Postgres JSONB containment check for GIN index hit.
            sql.append(" AND u.candidate_groups @> CAST(:candidateGroup AS jsonb)");
            countSql.append(" AND u.candidate_groups @> CAST(:candidateGroup AS jsonb)");
            params.put("candidateGroup", "[\"" + candidateGroup + "\"]");
        }
        if (states != null && !states.isEmpty()) {
            sql.append(" AND u.state IN (:states)");
            countSql.append(" AND u.state IN (:states)");
            params.put("states", states);
        }
        if (processInstanceId != null) {
            sql.append(" AND u.process_instance_id = :processInstanceId");
            countSql.append(" AND u.process_instance_id = :processInstanceId");
            params.put("processInstanceId", processInstanceId);
        }
        if (bpmnProcessId != null) {
            sql.append(" AND u.bpmn_process_id = :bpmnProcessId");
            countSql.append(" AND u.bpmn_process_id = :bpmnProcessId");
            params.put("bpmnProcessId", bpmnProcessId);
        }
        if (bpmnElementId != null) {
            sql.append(" AND u.bpmn_element_id = :bpmnElementId");
            countSql.append(" AND u.bpmn_element_id = :bpmnElementId");
            params.put("bpmnElementId", bpmnElementId);
        }

        // Step 3: Force stable sorting order.
        sql.append(" ORDER BY u.created_at DESC");

        // Step 4: Create Native Queries and bind parameters.
        Query query = entityManager.createNativeQuery(sql.toString(), UserTaskEntity.class);
        Query countQuery = entityManager.createNativeQuery(countSql.toString());
        params.forEach((k, v) -> {
            query.setParameter(k, v);
            countQuery.setParameter(k, v);
        });

        // Step 5: Apply pagination window limits.
        query.setFirstResult((int) pageable.getOffset()).setMaxResults(pageable.getPageSize());

        // Step 6: Map to Spring Data Page container.
        List<UserTaskEntity> content = query.getResultList();
        long total = ((Number) countQuery.getSingleResult()).longValue();
        return new PageImpl<>(content, pageable, total);
    }
}