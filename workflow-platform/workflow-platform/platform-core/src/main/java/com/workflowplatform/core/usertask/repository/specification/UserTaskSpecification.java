package com.workflowplatform.core.usertask.repository.specification;

import com.workflowplatform.core.usertask.dto.request.ListUserTasksRequest;
import com.workflowplatform.core.usertask.dto.request.LookupUserTasksRequest;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class UserTaskSpecification {

  private UserTaskSpecification() {}

  // ============================================================
  // LIST
  // ============================================================

  public static Specification<UserTaskEntity> list(
      UUID environmentId, ListUserTasksRequest request) {

    return (root, criteriaQuery, criteriaBuilder) -> {
      var predicates = base(environmentId, root, criteriaBuilder);

      if (request.state() != null && !request.state().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("state")), request.state().trim().toLowerCase()));
      }

      if (request.assignee() != null && !request.assignee().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("assignee")),
                request.assignee().trim().toLowerCase()));
      }

      if (request.processInstanceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processInstanceId"), request.processInstanceId()));
      }

      if (request.bpmnProcessId() != null && !request.bpmnProcessId().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(root.get("bpmnProcessId"), request.bpmnProcessId().trim()));
      }

      if (request.bpmnElementId() != null && !request.bpmnElementId().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(root.get("bpmnElementId"), request.bpmnElementId().trim()));
      }

      if (request.dueBefore() != null) {
        predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("dueDate"), request.dueBefore()));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }

  // ============================================================
  // LOOKUP
  // ============================================================

  public static Specification<UserTaskEntity> lookup(
      UUID environmentId, LookupUserTasksRequest request) {

    return (root, criteriaQuery, criteriaBuilder) -> {
      var predicates = base(environmentId, root, criteriaBuilder);

      if (request.processInstanceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processInstanceId"), request.processInstanceId()));
      }

      if (request.assignee() != null && !request.assignee().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("assignee")),
                request.assignee().trim().toLowerCase()));
      }

      if (request.state() != null && !request.state().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("state")), request.state().trim().toLowerCase()));
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }

  // ============================================================
  // HELPERS
  // ============================================================

  private static ArrayList<Predicate> base(
      UUID environmentId,
      jakarta.persistence.criteria.Root<UserTaskEntity> root,
      jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder) {

    var predicates = new ArrayList<Predicate>();
    predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
    return predicates;
  }
}
