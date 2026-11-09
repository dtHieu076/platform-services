package com.workflowplatform.core.incident.repository.specification;

import com.workflowplatform.core.incident.dto.IncidentContracts.ListIncidentsRequest;
import com.workflowplatform.core.incident.entity.IncidentEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class IncidentSpecification {

    private IncidentSpecification() {
    }

    /**
     * NOTE: {@code environmentId} param hiện không dùng — env filter làm ở service layer
     * (in-memory) vì IncidentEntity không có cột environment_id. Sẽ filter đúng ở DB khi
     * thêm cột hoặc join qua process_instance_projection.
     */
    public static Specification<IncidentEntity> fromRequest(
            UUID environmentId, ListIncidentsRequest request) {
        return (root, cq, cb) -> {
            List<Predicate> ps = new ArrayList<>();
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