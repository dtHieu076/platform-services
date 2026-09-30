package com.workflowplatform.core.integration.infrastructure.persistence.specification;

import com.workflowplatform.core.integration.application.query.ListServicesQuery;
import com.workflowplatform.core.integration.infrastructure.persistence.entity.ServiceJpaEntity;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class ServiceJpaSpecification {

    private ServiceJpaSpecification() {
    }

    public static Specification<ServiceJpaEntity> fromQuery(ListServicesQuery query, Instant connectionCutoff) {
        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(criteriaBuilder.equal(root.get("environmentId"), query.environmentId()));
            predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));

            if (query.search() != null) {
                String pattern = "%" + query.search().toLowerCase(Locale.ROOT) + "%";

                predicates.add(criteriaBuilder.or(criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                        criteriaBuilder.like(criteriaBuilder.lower(root.get("displayName")), pattern)));
            }

            if (query.ownerTeamId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("ownerTeamId"), query.ownerTeamId()));
            }

            if (query.status() != null) {
                predicates.add(criteriaBuilder.equal(criteriaBuilder.lower(root.get("status")), query.status()));
            }

            if (query.connectionStatus() != null) {
                predicates.add(connectionStatusPredicate(root, criteriaBuilder, query.connectionStatus(), connectionCutoff));
            }

            return criteriaBuilder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate connectionStatusPredicate(jakarta.persistence.criteria.Root<ServiceJpaEntity> root,
            jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder, String connectionStatus, Instant connectionCutoff) {
        return switch (connectionStatus) {
            case "online" -> criteriaBuilder.and(criteriaBuilder.isNotNull(root.get("lastHeartbeatAt")),
                    criteriaBuilder.greaterThanOrEqualTo(root.get("lastHeartbeatAt"), connectionCutoff));

            case "offline" -> criteriaBuilder.and(criteriaBuilder.isNotNull(root.get("lastHeartbeatAt")),
                    criteriaBuilder.lessThan(root.get("lastHeartbeatAt"), connectionCutoff));

            case "unknown" -> criteriaBuilder.isNull(root.get("lastHeartbeatAt"));

            default -> throw new IllegalArgumentException("Unsupported connectionStatus: " + connectionStatus);
        };
    }
}
