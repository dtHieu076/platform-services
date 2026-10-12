package com.workflowplatform.core.identityaccess.team.repository.specification;

import com.workflowplatform.core.identityaccess.team.dto.request.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.entity.TeamEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import org.springframework.data.jpa.domain.Specification;

public final class TeamSpecification {

  private TeamSpecification() {}

  public static Specification<TeamEntity> fromRequest(ListTeamsRequest request) {
    return (root, cq, cb) -> {
      var predicates = new ArrayList<Predicate>();

      // 1. Status filter (active | deleted | all)
      String status = request.status() == null ? "active" : request.status();
      switch (status) {
        case "active" -> predicates.add(cb.isNull(root.get("deletedAt")));
        case "deleted" -> predicates.add(cb.isNotNull(root.get("deletedAt")));
        case "all" -> {
          /* no filter */
        }
        default -> throw new IllegalArgumentException("Invalid status: " + status);
      }

      // 2. Search filter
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
