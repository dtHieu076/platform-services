package com.workflowplatform.core.notification.infrastructure.persistence.adapter;

import com.workflowplatform.core.notification.application.mapper.AlertRuleViewMapper;
import com.workflowplatform.core.notification.application.port.out.AlertRuleRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListAlertRulesQuery;
import com.workflowplatform.core.notification.application.view.AlertRulePageView;
import com.workflowplatform.core.notification.domain.model.AlertRule;
import com.workflowplatform.core.notification.infrastructure.persistence.mapper.AlertRuleJpaMapper;
import com.workflowplatform.core.notification.infrastructure.persistence.repository.AlertRuleSpringDataRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;

public final class JpaAlertRuleRepositoryAdapter implements AlertRuleRepositoryPort {
    private final AlertRuleSpringDataRepository repository; private final AlertRuleJpaMapper mapper; private final AlertRuleViewMapper viewMapper;
    public JpaAlertRuleRepositoryAdapter(AlertRuleSpringDataRepository repository, AlertRuleJpaMapper mapper, AlertRuleViewMapper viewMapper) { this.repository=repository; this.mapper=mapper; this.viewMapper=viewMapper; }
    public AlertRule save(AlertRule rule) { return mapper.toDomain(repository.save(mapper.toEntity(rule))); }
    public Optional<AlertRule> findById(UUID id) { return repository.findById(id).map(mapper::toDomain); }
    public void delete(UUID id) { repository.deleteById(id); }
    public AlertRulePageView list(ListAlertRulesQuery query) { var p=repository.findAll(PageRequest.of(Math.max(0, query.page()-1), Math.max(1, query.pageSize()))); return new AlertRulePageView(p.stream().map(mapper::toDomain).map(viewMapper::toView).toList(), p.getTotalElements(), query.page(), query.pageSize()); }
}
