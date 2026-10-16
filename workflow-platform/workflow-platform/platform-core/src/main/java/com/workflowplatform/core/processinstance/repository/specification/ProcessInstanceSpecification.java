package com.workflowplatform.core.processinstance.repository.specification;

import com.workflowplatform.core.incident.entity.IncidentEntity;
import com.workflowplatform.core.processdefinition.entity.ProcessDefinitionEntity;
import com.workflowplatform.core.processinstance.dto.request.ListProcessInstancesRequest;
import com.workflowplatform.core.processinstance.entity.ProcessInstanceEntity;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class ProcessInstanceSpecification {

  private static final String STATUS_OPEN = "open";

  private ProcessInstanceSpecification() {}

  public static Specification<ProcessInstanceEntity> fromRequest(
      UUID environmentId, ListProcessInstancesRequest request, ActorPrincipal actor) {

    return (root, criteriaQuery, criteriaBuilder) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(criteriaBuilder.equal(root.get("environmentId"), environmentId));
      predicates.add(criteriaBuilder.notEqual(root.get("status"), "placeholder"));

      if (request.status() != null && !request.status().isEmpty()) {
        List<String> lowered =
            request.status().stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        predicates.add(criteriaBuilder.lower(root.get("status")).in(lowered));
      }

      if (request.processDefinitionId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("processDefinitionId"), request.processDefinitionId()));
      }

      if (request.processKey() != null) {
        predicates.add(criteriaBuilder.equal(root.get("processKey"), request.processKey()));
      }

      if (request.businessKey() != null) {
        predicates.add(criteriaBuilder.equal(root.get("businessKey"), request.businessKey()));
      }

      if (request.startedByServiceId() != null) {
        predicates.add(
            criteriaBuilder.equal(root.get("startedByServiceId"), request.startedByServiceId()));
      }

      if (request.startedAfter() != null) {
        predicates.add(
            criteriaBuilder.greaterThanOrEqualTo(root.get("startTime"), request.startedAfter()));
      }
      if (request.startedBefore() != null) {
        predicates.add(
            criteriaBuilder.lessThanOrEqualTo(root.get("startTime"), request.startedBefore()));
      }

      if (Boolean.TRUE.equals(request.hasIncident())) {
        Subquery<UUID> incidentSubquery = criteriaQuery.subquery(UUID.class);
        Root<IncidentEntity> incident = incidentSubquery.from(IncidentEntity.class);
        incidentSubquery
            .select(incident.get("id"))
            .where(
                criteriaBuilder.equal(incident.get("processInstanceId"), root.get("id")),
                criteriaBuilder.equal(criteriaBuilder.lower(incident.get("status")), STATUS_OPEN));
        predicates.add(criteriaBuilder.exists(incidentSubquery));
      }

      if (!actor.isPlatformAdmin()) {
        if (actor.teamScopeIds().isEmpty()) {
          predicates.add(criteriaBuilder.disjunction());
        } else {
          Subquery<UUID> pdSubquery = criteriaQuery.subquery(UUID.class);
          Root<ProcessDefinitionEntity> pd = pdSubquery.from(ProcessDefinitionEntity.class);
          pdSubquery.select(pd.get("id")).where(pd.get("ownerTeamId").in(actor.teamScopeIds()));
          predicates.add(root.get("processDefinitionId").in(pdSubquery));
        }
      }

      return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
    };
  }
}
