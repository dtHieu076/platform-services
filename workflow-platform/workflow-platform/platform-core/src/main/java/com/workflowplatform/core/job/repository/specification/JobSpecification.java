package com.workflowplatform.core.job.repository.specification;

import com.workflowplatform.core.job.dto.request.ListJobsRequest;
import com.workflowplatform.core.job.entity.JobEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class JobSpecification {

  private JobSpecification() {}

  public static Specification<JobEntity> fromRequest(UUID environmentId, ListJobsRequest request) {

    return (root, criteriaQuery, criteriaBuilder) -> {
      var predicates = new ArrayList<Predicate>();

      predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));

      if (request.statuses() != null && !request.statuses().isEmpty()) {
        predicates.add(root.get("status").in(request.statuses()));
      }

      if (request.topicId() != null) {
        predicates.add(criteriaBuilder.equal(root.get("topicId"), request.topicId()));
      }
      if (request.topicName() != null && !request.topicName().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("topicName")),
                request.topicName().trim().toLowerCase()));
      }

      if (request.processDefinitionId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processDefinitionId"), request.processDefinitionId()));
      }
      if (request.processInstanceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processInstanceId"), request.processInstanceId()));
      }

      if (request.lockedByServiceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("lockedByServiceId"), request.lockedByServiceId()));
      }

      if (request.createdAfter() != null) {
        predicates.add(
            criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), request.createdAfter()));
      }
      if (request.createdBefore() != null) {
        predicates.add(
            criteriaBuilder.lessThanOrEqualTo(root.get("createdAt"), request.createdBefore()));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }
}
