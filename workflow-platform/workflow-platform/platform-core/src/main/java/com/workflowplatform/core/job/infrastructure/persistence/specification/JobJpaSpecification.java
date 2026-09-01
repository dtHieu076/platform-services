package com.workflowplatform.core.job.infrastructure.persistence.specification;

import com.workflowplatform.core.job.application.query.ListJobsQuery;
import com.workflowplatform.core.job.infrastructure.persistence.entity.JobJpaEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class JobJpaSpecification {
    private JobJpaSpecification() {
    }

    public static Specification<JobJpaEntity> list(UUID environmentId, ListJobsQuery query, boolean platformAdmin, Set<UUID> scopedTeamIds) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
            if (query.statuses() != null && !query.statuses().isEmpty()) {
                predicates.add(root.get("status").in(query.statuses()));
            }
            if (query.topicId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("topicId"), query.topicId()));
            }
            if (query.topicName() != null && !query.topicName().isBlank()) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("topicName")), query.topicName().trim().toLowerCase()));
            }
            if (query.processDefinitionId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("processDefinitionId"), query.processDefinitionId()));
            }
            if (query.processInstanceId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("processInstanceId"), query.processInstanceId()));
            }
            if (query.lockedByServiceId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("lockedByServiceId"), query.lockedByServiceId()));
            }
            if (query.createdAfter() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), query.createdAfter()));
            }
            if (query.createdBefore() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), query.createdBefore()));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
