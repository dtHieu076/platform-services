package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.api.dto.response.PerformanceInsightResponse;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import com.workflowplatform.core.selfhealing.domain.performance.enums.DiagnosisType;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import com.workflowplatform.core.selfhealing.repository.PerformanceInsightRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerformanceInsightQueryService {

  public enum Feedback {
    USEFUL,
    FALSE_ALARM,
    ACKNOWLEDGED,
    DISMISSED
  }

  public record Filter(
      UUID environmentId,
      PerformanceInsightStatus status,
      String elementId,
      String processKey,
      DiagnosisType diagnosisType,
      Instant from,
      Instant to) {}

  public record PagedResult(
      List<PerformanceInsightResponse> items, int page, int pageSize, long totalItems) {}

  private final PerformanceInsightRepository repository;

  public PerformanceInsightQueryService(PerformanceInsightRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public PagedResult list(Filter filter, int page, int pageSize) {
    Specification<PerformanceInsightEntity> spec =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();
          if (filter.environmentId() != null)
            predicates.add(cb.equal(root.get("environmentId"), filter.environmentId()));
          if (filter.status() != null)
            predicates.add(cb.equal(root.get("status"), filter.status()));
          if (filter.elementId() != null)
            predicates.add(cb.equal(root.get("elementId"), filter.elementId()));
          if (filter.processKey() != null && !filter.processKey().isBlank())
            predicates.add(cb.equal(root.get("processKey"), filter.processKey()));
          if (filter.diagnosisType() != null)
            predicates.add(cb.equal(root.get("diagnosisType"), filter.diagnosisType()));
          if (filter.from() != null)
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.from()));
          if (filter.to() != null)
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.to()));
          return cb.and(predicates.toArray(new Predicate[0]));
        };

    int safePage = Math.max(0, page - 1);
    int safePageSize = Math.max(1, Math.min(pageSize, 100));
    var pageable =
        PageRequest.of(safePage, safePageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    Page<PerformanceInsightEntity> result = repository.findAll(spec, pageable);

    return new PagedResult(
        result.getContent().stream().map(PerformanceInsightResponse::from).toList(),
        page,
        pageSize,
        result.getTotalElements());
  }

  @Transactional(readOnly = true)
  public Optional<PerformanceInsightResponse> get(UUID id) {
    return repository.findById(id).map(PerformanceInsightResponse::from);
  }

  @Transactional
  public boolean applyFeedback(UUID id, Feedback feedback) {
    return repository
        .findById(id)
        .map(entity -> {
          switch (feedback) {
            case USEFUL -> entity.acknowledge();
            case FALSE_ALARM -> entity.markFalseAlarm();
            case ACKNOWLEDGED -> entity.acknowledge();
            case DISMISSED -> entity.dismiss();
          }
          repository.save(entity);
          return true;
        })
        .orElse(false);
  }
}
