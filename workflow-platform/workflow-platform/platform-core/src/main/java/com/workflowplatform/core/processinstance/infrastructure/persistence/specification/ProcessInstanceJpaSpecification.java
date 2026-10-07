package com.workflowplatform.core.processinstance.infrastructure.persistence.specification;

import com.workflowplatform.core.incident.infrastructure.persistence.entity.IncidentJpaEntity;
import com.workflowplatform.core.processdefinition.infrastructure.persistence.entity.ProcessDefinitionJpaEntity;
import com.workflowplatform.core.processinstance.application.query.ListProcessInstancesQuery;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceJpaEntity;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/**
 * Build Specification cho list process instances.
 */
public final class ProcessInstanceJpaSpecification {

  private static final String STATUS_OPEN = "open";

  private ProcessInstanceJpaSpecification() {}

  public static Specification<ProcessInstanceJpaEntity> list(ListProcessInstancesQuery query) {
    return (root, cq, cb) -> {
      List<Predicate> predicates = new ArrayList<>();

      predicates.add(cb.equal(root.get("environmentId"), query.environmentId()));

      if (!query.statuses().isEmpty()) {
        List<String> lowered =
            query.statuses().stream().map(s -> s.toLowerCase(Locale.ROOT)).toList();
        predicates.add(cb.lower(root.get("status")).in(lowered));
      }

      if (query.processDefinitionId() != null) {
        predicates.add(cb.equal(root.get("processDefinitionId"), query.processDefinitionId()));
      }

      if (query.processKey() != null) {
        predicates.add(cb.equal(root.get("processKey"), query.processKey()));
      }

      if (query.businessKey() != null) {
        predicates.add(cb.equal(root.get("businessKey"), query.businessKey()));
      }

      if (query.startedByServiceId() != null) {
        predicates.add(cb.equal(root.get("startedByServiceId"), query.startedByServiceId()));
      }

      if (query.startedAfter() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("startTime"), query.startedAfter()));
      }

      if (query.startedBefore() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("startTime"), query.startedBefore()));
      }

      if (Boolean.TRUE.equals(query.hasIncident())) {
        Subquery<UUID> incidentSubquery = cq.subquery(UUID.class);
        Root<IncidentJpaEntity> incident = incidentSubquery.from(IncidentJpaEntity.class);
        incidentSubquery
            .select(incident.get("id"))
            .where(
                cb.equal(incident.get("processInstanceId"), root.get("id")),
                cb.equal(cb.lower(incident.get("status")), STATUS_OPEN));
        predicates.add(cb.exists(incidentSubquery));
      }

      if (!query.isPlatformAdmin()) {
        if (query.scopeTeamIds().isEmpty()) {
          predicates.add(cb.disjunction());
        } else {
          Subquery<UUID> processDefinitionSubquery = cq.subquery(UUID.class);
          Root<ProcessDefinitionJpaEntity> pd =
              processDefinitionSubquery.from(ProcessDefinitionJpaEntity.class);
          processDefinitionSubquery
              .select(pd.get("id"))
              .where(pd.get("ownerTeamId").in(query.scopeTeamIds()));
          predicates.add(root.get("processDefinitionId").in(processDefinitionSubquery));
        }
      }

      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
