package com.workflowplatform.core.identityaccess.team.repository.specification;

import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class TeamSpecification {

    private TeamSpecification() {
    }

    public static Specification<TeamEntity> fromRequest(
            UUID organizationId, ListTeamsRequest request) {

        return (root, cq, cb) -> {
            var predicates = new ArrayList<Predicate>();

            predicates.add(cb.equal(root.get("organizationId"), organizationId));

            String status = request.safeStatus();
            switch (status) {
                case "active" -> predicates.add(cb.isNull(root.get("deletedAt")));
                case "deleted" -> predicates.add(cb.isNotNull(root.get("deletedAt")));
                case "all" -> {
                    // no filter
                }
                default -> throw new IllegalArgumentException("Invalid status: " + status);
            }

            String search = request.search();
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.toLowerCase() + "%";
                predicates.add(
                        cb.or(
                                cb.like(cb.lower(root.get("name")), pattern),
                                cb.like(cb.lower(root.get("displayName")), pattern)));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}