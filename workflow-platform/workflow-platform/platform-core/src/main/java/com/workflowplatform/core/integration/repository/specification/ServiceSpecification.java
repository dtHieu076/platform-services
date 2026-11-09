package com.workflowplatform.core.integration.repository.specification;

import com.workflowplatform.core.integration.dto.ServiceContracts.ListServicesRequest;
import com.workflowplatform.core.integration.entity.ServiceEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class ServiceSpecification {

    private ServiceSpecification() {
    }

    public static Specification<ServiceEntity> fromRequest(
            UUID environmentId, ListServicesRequest request) {

        return (root, criteriaQuery, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Environment isolation
            predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));

            // 2. Không lấy service đã soft-delete
            predicates.add(criteriaBuilder.isNull(root.get("deletedAt")));

            // 3. Search theo name hoặc displayName
            if (request.search() != null && !request.search().isBlank()) {
                String pattern = "%" + request.search().toLowerCase(Locale.ROOT) + "%";
                predicates.add(
                        criteriaBuilder.or(
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                                criteriaBuilder.like(criteriaBuilder.lower(root.get("displayName")), pattern)));
            }

            // 4. Filter theo owner team
            if (request.ownerTeamId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("ownerTeamId"), request.ownerTeamId()));
            }

            // 5. Filter theo status
            if (request.status() != null && !request.status().isBlank()) {
                predicates.add(
                        criteriaBuilder.equal(
                                criteriaBuilder.lower(root.get("status")),
                                request.status().toLowerCase(Locale.ROOT)));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}