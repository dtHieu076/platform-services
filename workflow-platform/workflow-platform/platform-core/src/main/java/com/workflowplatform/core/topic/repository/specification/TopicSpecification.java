package com.workflowplatform.core.topic.repository.specification;

import com.workflowplatform.core.topic.dto.request.ListTopicsRequest;
import com.workflowplatform.core.topic.entity.TopicEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class TopicSpecification {

  private TopicSpecification() {}

  public static Specification<TopicEntity> fromRequest(
      UUID environmentId, ListTopicsRequest request) {

    return (root, criteriaQuery, criteriaBuilder) -> {
      var predicates = new ArrayList<Predicate>();

      // 1. Environment isolation
      predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));

      // 2. Filter theo status
      if (request.status() != null && !request.status().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("status")), request.status().trim().toLowerCase()));
      }

      // 3. Search theo name hoặc description
      if (request.keyword() != null && !request.keyword().isBlank()) {
        String pattern = "%" + request.keyword().trim().toLowerCase() + "%";
        predicates.add(
            criteriaBuilder.or(
                criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern),
                criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern)));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }
}
