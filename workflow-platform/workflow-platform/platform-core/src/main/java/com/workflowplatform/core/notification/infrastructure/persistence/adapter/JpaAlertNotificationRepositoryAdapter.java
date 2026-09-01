package com.workflowplatform.core.notification.infrastructure.persistence.adapter;

import com.workflowplatform.core.notification.application.port.out.AlertNotificationRepositoryPort;
import com.workflowplatform.core.notification.domain.model.AlertNotification;
import com.workflowplatform.core.notification.infrastructure.persistence.mapper.AlertNotificationJpaMapper;
import com.workflowplatform.core.notification.infrastructure.persistence.repository.AlertNotificationSpringDataRepository;

public final class JpaAlertNotificationRepositoryAdapter implements AlertNotificationRepositoryPort {
    private final AlertNotificationSpringDataRepository repository; private final AlertNotificationJpaMapper mapper;
    public JpaAlertNotificationRepositoryAdapter(AlertNotificationSpringDataRepository repository, AlertNotificationJpaMapper mapper) { this.repository=repository; this.mapper=mapper; }
    public AlertNotification save(AlertNotification notification) { return mapper.toDomain(repository.save(mapper.toEntity(notification))); }
}
