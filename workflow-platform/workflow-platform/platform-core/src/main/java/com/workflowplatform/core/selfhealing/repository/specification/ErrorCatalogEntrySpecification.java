package com.workflowplatform.core.selfhealing.repository.specification;

import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ListCatalogRequest;
import com.workflowplatform.core.selfhealing.domain.catalog.entity.ErrorCatalogEntryEntity;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class ErrorCatalogEntrySpecification {

  private ErrorCatalogEntrySpecification() {}

  public static Specification<ErrorCatalogEntryEntity> fromRequest(
      UUID environmentId, ListCatalogRequest req) {
    return (root, cq, cb) -> {
      List<Predicate> ps = new ArrayList<>();
      ps.add(cb.equal(root.get("environmentId"), environmentId));

      if (req.source() != null && !req.source().isBlank()) {
        ps.add(cb.equal(root.get("source"), req.source().toUpperCase(Locale.ROOT)));
      }
      if (req.suggestionStatus() != null && !req.suggestionStatus().isBlank()) {
        ps.add(
            cb.equal(
                root.get("suggestionStatus"), req.suggestionStatus().toUpperCase(Locale.ROOT)));
      }
      if (req.enabled() != null) {
        ps.add(cb.equal(root.get("enabled"), req.enabled()));
      }
      if (req.processDefinitionId() != null) {
        ps.add(cb.equal(root.get("scopeProcessDefinitionId"), req.processDefinitionId()));
      }
      if (req.jobType() != null && !req.jobType().isBlank()) {
        ps.add(cb.equal(root.get("scopeJobType"), req.jobType()));
      }
      if (req.search() != null && !req.search().isBlank()) {
        String pattern = "%" + req.search().toLowerCase(Locale.ROOT) + "%";
        ps.add(
            cb.or(
                cb.like(cb.lower(root.get("code")), pattern),
                cb.like(cb.lower(root.get("businessMeaning")), pattern)));
      }
      return cb.and(ps.toArray(new Predicate[0]));
    };
  }
}
