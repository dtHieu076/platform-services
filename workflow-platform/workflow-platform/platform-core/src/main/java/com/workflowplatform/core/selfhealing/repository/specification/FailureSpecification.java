package com.workflowplatform.core.selfhealing.repository.specification;

import com.workflowplatform.core.selfhealing.api.dto.FailureContracts.ListFailuresRequest;
import com.workflowplatform.core.selfhealing.domain.incident.entity.FailureEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class FailureSpecification {

  private FailureSpecification() {}

  public static Specification<FailureEntity> fromRequest(
      UUID environmentId, ListFailuresRequest req) {
    return (root, cq, cb) -> {
      List<Predicate> ps = new ArrayList<>();
      ps.add(cb.equal(root.get("environmentId"), environmentId));

      if (req.status() != null && !req.status().isEmpty()) {
        List<String> statuses = req.status().stream().map(s -> s.toUpperCase(Locale.ROOT)).toList();
        ps.add(root.get("status").in(statuses));
      }
      if (req.severity() != null && !req.severity().isEmpty()) {
        List<String> sevs = req.severity().stream().map(s -> s.toUpperCase(Locale.ROOT)).toList();
        ps.add(root.get("severity").in(sevs));
      }
      if (req.type() != null && !req.type().isEmpty()) {
        List<String> types = req.type().stream().map(s -> s.toUpperCase(Locale.ROOT)).toList();
        ps.add(root.get("type").in(types));
      }
      if (req.processDefinitionId() != null) {
        ps.add(cb.equal(root.get("processDefinitionId"), req.processDefinitionId()));
      }
      if (req.elementId() != null && !req.elementId().isBlank()) {
        ps.add(cb.equal(root.get("elementId"), req.elementId()));
      }
      if (req.jobType() != null && !req.jobType().isBlank()) {
        ps.add(cb.equal(root.get("jobType"), req.jobType()));
      }
      if (req.fingerprint() != null && !req.fingerprint().isBlank()) {
        ps.add(cb.equal(root.get("fingerprint"), req.fingerprint()));
      }
      if (req.detectedAfter() != null) {
        ps.add(cb.greaterThanOrEqualTo(root.get("detectedAt"), req.detectedAfter()));
      }
      if (req.detectedBefore() != null) {
        ps.add(cb.lessThanOrEqualTo(root.get("detectedAt"), req.detectedBefore()));
      }
      return cb.and(ps.toArray(new Predicate[0]));
    };
  }
}
