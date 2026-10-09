package com.workflowplatform.core.usertask.infrastructure.persistence.specification;

import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.infrastructure.persistence.entity.UserTaskJpaEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

@Component
public final class UserTaskJpaSpecification {
  private UserTaskJpaSpecification() {}

  public static Specification<UserTaskJpaEntity> list(
      UUID environmentId, ListUserTasksQuery query) {
    return (root, criteriaQuery, criteriaBuilder) -> {
      var predicates = base(environmentId, root, criteriaBuilder);
      if (query.state() != null && !query.state().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("state")), query.state().trim().toLowerCase()));
      }
      if (query.assignee() != null && !query.assignee().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("assignee")),
                query.assignee().trim().toLowerCase()));
      }
      if (query.processInstanceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processInstanceId"), query.processInstanceId()));
      }
      if (query.bpmnProcessId() != null && !query.bpmnProcessId().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(root.get("bpmnProcessId"), query.bpmnProcessId().trim()));
      }
      if (query.bpmnElementId() != null && !query.bpmnElementId().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(root.get("bpmnElementId"), query.bpmnElementId().trim()));
      }
      if (query.dueBefore() != null) {
        predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("dueDate"), query.dueBefore()));
      }
      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }

  public static Specification<UserTaskJpaEntity> lookup(
      UUID environmentId, LookupUserTasksQuery query) {
    return (root, criteriaQuery, criteriaBuilder) -> {
      var predicates = base(environmentId, root, criteriaBuilder);
      if (query.processInstanceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processInstanceId"), query.processInstanceId()));
      }
      if (query.assignee() != null && !query.assignee().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("assignee")),
                query.assignee().trim().toLowerCase()));
      }
      if (query.state() != null && !query.state().isBlank()) {
        predicates.add(
            criteriaBuilder.equal(
                criteriaBuilder.lower(root.get("state")), query.state().trim().toLowerCase()));
      }
      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }

  private static ArrayList<Predicate> base(
      UUID environmentId,
      jakarta.persistence.criteria.Root<UserTaskJpaEntity> root,
      jakarta.persistence.criteria.CriteriaBuilder criteriaBuilder) {
    var predicates = new ArrayList<Predicate>();
    predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
    return predicates;
  }
}
