package com.workflowplatform.core.job.repository.specification;

import com.workflowplatform.core.job.dto.request.ListJobsRequest;
import com.workflowplatform.core.job.entity.JobProjectionEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * Specification builder cho query list job.
 *
 * <p>Mọi filter trong {@link ListJobsRequest} đều optional.
 */
public final class JobProjectionSpecification {

  private JobProjectionSpecification() {}

  public static Specification<JobProjectionEntity> fromRequest(
      UUID environmentId, ListJobsRequest request) {

    return (root, query, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      // Environment bắt buộc
      predicates.add(cb.equal(root.get("environmentId"), environmentId));

      // Status
      if (request.statuses() != null && !request.statuses().isEmpty()) {
        predicates.add(root.get("status").in(request.statuses()));
      }

      // Topic
      if (request.topicId() != null) {
        predicates.add(cb.equal(root.get("topicId"), request.topicId()));
      }
      if (request.topicName() != null && !request.topicName().isBlank()) {
        predicates.add(cb.equal(root.get("topicName"), request.topicName()));
      }

      // Process definition
      if (request.processDefinitionId() != null) {
        predicates.add(cb.equal(root.get("processDefinitionId"), request.processDefinitionId()));
      }

      // Process instance
      if (request.processInstanceId() != null) {
        predicates.add(cb.equal(root.get("processInstanceId"), request.processInstanceId()));
      }

      // Locked by service
      if (request.lockedByServiceId() != null) {
        predicates.add(cb.equal(root.get("lockedByServiceId"), request.lockedByServiceId()));
      }

      // Time range
      if (request.createdAfter() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), request.createdAfter()));
      }
      if (request.createdBefore() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), request.createdBefore()));
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
