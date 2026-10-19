package com.workflowplatform.core.incident.repository.specification;

import com.workflowplatform.core.incident.dto.request.ListIncidentsRequest;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class IncidentSpecification {

  private IncidentSpecification() {}

  public static Specification<IncidentEntity> fromRequest(
      UUID environmentId, ListIncidentsRequest request) {
    return (root, cq, cb) -> {
      List<Predicate> ps = new ArrayList<>();
      // Environment filter — join qua process_instance_projection.
      // Vì IncidentEntity không có environment_id (đã drop job_id ở V55),
      // filter theo processInstanceId thuộc environment.
      // Đơn giản: filter theo processDefinitionId nếu có, còn environment được
      // check ở service layer qua ProcessInstanceLookupPort.
      if (request.status() != null && !request.status().isBlank()) {
        ps.add(cb.equal(cb.lower(root.get("status")), request.status().toLowerCase()));
      }
      if (request.processDefinitionId() != null) {
        ps.add(cb.equal(root.get("processDefinitionId"), request.processDefinitionId()));
      }
      if (request.topicId() != null) {
        ps.add(cb.equal(root.get("topicId"), request.topicId()));
      }
      if (request.incidentType() != null && !request.incidentType().isBlank()) {
        ps.add(cb.equal(root.get("incidentType"), request.incidentType()));
      }
      if (request.createdAfter() != null) {
        ps.add(cb.greaterThanOrEqualTo(root.get("createdAt"), request.createdAfter()));
      }
      if (request.createdBefore() != null) {
        ps.add(cb.lessThanOrEqualTo(root.get("createdAt"), request.createdBefore()));
      }
      return cb.and(ps.toArray(new Predicate[0]));
    };
  }
}
