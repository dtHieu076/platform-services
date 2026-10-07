package com.workflowplatform.core.processinstance.infrastructure.persistence.adapter;

import com.workflowplatform.core.processinstance.application.port.out.ProcessInstanceTimelineQueryPort;
import com.workflowplatform.core.processinstance.application.query.GetProcessInstanceTimelineQuery;
import com.workflowplatform.core.processinstance.application.view.ProcessInstanceTimelineView;
import com.workflowplatform.core.processinstance.infrastructure.persistence.entity.ProcessInstanceTimelineEventJpaEntity;
import com.workflowplatform.core.processinstance.infrastructure.persistence.mapper.ProcessInstanceTimelineEventJpaMapper;
import com.workflowplatform.core.processinstance.infrastructure.persistence.repository.ProcessInstanceTimelineEventSpringDataRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public final class JpaProcessInstanceTimelineQueryAdapter
    implements ProcessInstanceTimelineQueryPort {

  private final ProcessInstanceTimelineEventSpringDataRepository repository;
  private final ProcessInstanceTimelineEventJpaMapper mapper;

  public JpaProcessInstanceTimelineQueryAdapter(
      ProcessInstanceTimelineEventSpringDataRepository repository,
      ProcessInstanceTimelineEventJpaMapper mapper) {
    this.repository = Objects.requireNonNull(repository, "repository");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
  }

  @Override
  public ProcessInstanceTimelineView query(GetProcessInstanceTimelineQuery q) {
    Sort sort =
        Sort.by(Sort.Direction.ASC, "occurredAt")
            .and(Sort.by(Sort.Direction.ASC, "createdAt"))
            .and(Sort.by(Sort.Direction.ASC, "id"));

    PageRequest pageRequest = PageRequest.of(q.safePage() - 1, q.safePageSize(), sort);
    Page<ProcessInstanceTimelineEventJpaEntity> page = repository.findAll(spec(q), pageRequest);

    return new ProcessInstanceTimelineView(
        q.processInstanceId(),
        page.getContent().stream().map(mapper::toView).toList(),
        page.getTotalElements(),
        q.safePage(),
        q.safePageSize());
  }

  private Specification<ProcessInstanceTimelineEventJpaEntity> spec(
      GetProcessInstanceTimelineQuery q) {
    return (root, cq, cb) -> {
      List<Predicate> predicates = new ArrayList<>();
      predicates.add(cb.equal(root.get("processInstanceId"), q.processInstanceId()));
      predicates.add(cb.equal(root.get("environmentId"), q.environmentId()));
      if (q.from() != null) {
        predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), q.from()));
      }
      if (q.to() != null) {
        predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), q.to()));
      }
      if (!q.eventTypes().isEmpty()) {
        predicates.add(root.get("eventType").in(q.eventTypes()));
      }
      return cb.and(predicates.toArray(new Predicate[0]));
    };
  }
}
