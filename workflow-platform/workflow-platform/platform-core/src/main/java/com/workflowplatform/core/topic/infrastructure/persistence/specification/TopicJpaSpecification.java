package com.workflowplatform.core.topic.infrastructure.persistence.specification;

import com.workflowplatform.core.topic.application.query.ListTopicsQuery;
import com.workflowplatform.core.topic.infrastructure.persistence.entity.TopicJpaEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class TopicJpaSpecification {
    private TopicJpaSpecification() {
    }

    public static Specification<TopicJpaEntity> list(UUID environmentId, ListTopicsQuery query) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
            if (query.status() != null && !query.status().isBlank()) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("status")), query.status().trim().toLowerCase()));
            }
            if (query.keyword() != null && !query.keyword().isBlank()) {
                var keyword = "%" + query.keyword().trim().toLowerCase() + "%";
                predicates.add(criteriaBuilder.or(
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), keyword),
                    criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), keyword)));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}
