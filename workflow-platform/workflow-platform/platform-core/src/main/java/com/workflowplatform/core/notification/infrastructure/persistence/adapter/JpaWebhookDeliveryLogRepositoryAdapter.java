package com.workflowplatform.core.notification.infrastructure.persistence.adapter;

import com.workflowplatform.core.notification.application.mapper.WebhookDeliveryLogViewMapper;
import com.workflowplatform.core.notification.application.port.out.WebhookDeliveryLogRepositoryPort;
import com.workflowplatform.core.notification.application.query.ListWebhookDeliveryLogsQuery;
import com.workflowplatform.core.notification.application.view.WebhookDeliveryLogPageView;
import com.workflowplatform.core.notification.domain.model.WebhookDeliveryLog;
import com.workflowplatform.core.notification.infrastructure.persistence.mapper.WebhookDeliveryLogJpaMapper;
import com.workflowplatform.core.notification.infrastructure.persistence.repository.WebhookDeliveryLogSpringDataRepository;
import org.springframework.data.domain.PageRequest;

public final class JpaWebhookDeliveryLogRepositoryAdapter implements WebhookDeliveryLogRepositoryPort {
    private final WebhookDeliveryLogSpringDataRepository repository; private final WebhookDeliveryLogJpaMapper mapper; private final WebhookDeliveryLogViewMapper viewMapper;
    public JpaWebhookDeliveryLogRepositoryAdapter(WebhookDeliveryLogSpringDataRepository repository, WebhookDeliveryLogJpaMapper mapper, WebhookDeliveryLogViewMapper viewMapper) { this.repository=repository; this.mapper=mapper; this.viewMapper=viewMapper; }
    public WebhookDeliveryLog save(WebhookDeliveryLog log) { return mapper.toDomain(repository.save(mapper.toEntity(log))); }
    public WebhookDeliveryLogPageView list(ListWebhookDeliveryLogsQuery query) { var p=repository.findAll(PageRequest.of(Math.max(0, query.page()-1), Math.max(1, query.pageSize()))); return new WebhookDeliveryLogPageView(p.stream().map(mapper::toDomain).map(viewMapper::toView).toList(), p.getTotalElements(), query.page(), query.pageSize()); }
}
