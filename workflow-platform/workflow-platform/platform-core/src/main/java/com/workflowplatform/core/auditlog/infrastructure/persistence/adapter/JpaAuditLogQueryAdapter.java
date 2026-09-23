package com.workflowplatform.core.auditlog.infrastructure.persistence.adapter;

import com.workflowplatform.core.auditlog.application.mapper.AuditLogViewMapper;
import com.workflowplatform.core.auditlog.application.port.out.AuditLogQueryPort;
import com.workflowplatform.core.auditlog.application.query.ExportAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.query.GetAuditLogDetailQuery;
import com.workflowplatform.core.auditlog.application.query.ListAuditLogsQuery;
import com.workflowplatform.core.auditlog.application.result.AuditLogDetailView;
import com.workflowplatform.core.auditlog.application.result.AuditLogPageView;
import com.workflowplatform.core.auditlog.infrastructure.persistence.entity.AuditLogJpaEntity;
import com.workflowplatform.core.auditlog.infrastructure.persistence.repository.AuditLogSpringDataRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

public final class JpaAuditLogQueryAdapter implements AuditLogQueryPort {

    private final AuditLogSpringDataRepository repository;
    private final AuditLogViewMapper viewMapper;

    public JpaAuditLogQueryAdapter(AuditLogSpringDataRepository repository, AuditLogViewMapper viewMapper) {
        this.repository = repository;
        this.viewMapper = viewMapper;
    }

    public AuditLogPageView list(ListAuditLogsQuery q) {
        var page = repository.findAll(spec(q), PageRequest.of(q.safePage() - 1, q.safePageSize(), Sort.by(Sort.Direction.DESC, "createdAt")));
        var items = page.getContent().stream().map(this::toDetail).map(viewMapper::toListItem).toList();
        return new AuditLogPageView(items, page.getTotalElements(), q.safePage(), q.safePageSize());
    }

    public AuditLogDetailView getDetail(GetAuditLogDetailQuery q) {
        return repository.findById(q.auditLogId()).filter(e -> q.environmentId() == null || q.environmentId().equals(e.getEnvironmentId())).map(this::toDetail).orElseThrow();
    }

    public List<AuditLogDetailView> exportRows(ExportAuditLogsQuery q) {
        ListAuditLogsQuery lq = new ListAuditLogsQuery(q.environmentId(), 1, q.safeLimit(), q.actorUserId(), q.action(), q.resourceType(), q.createdAfter(), q.createdBefore());
        return repository.findAll(spec(lq), PageRequest.of(0, q.safeLimit(), Sort.by(Sort.Direction.DESC, "createdAt"))).getContent().stream().map(this::toDetail).toList();
    }

    private Specification<AuditLogJpaEntity> spec(ListAuditLogsQuery q) {
        return (root, cq, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            if (q.environmentId() != null) {
                predicates.add(cb.equal(root.get("environmentId"), q.environmentId()));
            }
            if (q.actorUserId() != null) {
                predicates.add(cb.equal(root.get("actorUserId"), q.actorUserId()));
            }
            if (q.action() != null && !q.action().isBlank()) {
                predicates.add(cb.equal(root.get("action"), q.action()));
            }
            if (q.resourceType() != null && !q.resourceType().isBlank()) {
                predicates.add(cb.equal(root.get("resourceType"), q.resourceType()));
            }
            if (q.createdAfter() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), q.createdAfter()));
            }
            if (q.createdBefore() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), q.createdBefore()));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }

    private AuditLogDetailView toDetail(AuditLogJpaEntity e) {
        return new AuditLogDetailView(e.getId(), e.getEnvironmentId(), e.getActorType(), e.getActorUserId(), e.getActorServiceId(), null,
                e.getAction(), e.getResourceType(), e.getResourceId(), e.getResourceName(), e.getBeforeState(), e.getAfterState(), e.getReason(),
                e.getIpAddress(), e.getUserAgent(), e.getRequestId(), e.getCreatedAt());
    }
}
