package com.workflowplatform.core.notification.infrastructure.persistence.mapper;

import com.workflowplatform.core.notification.domain.model.NotificationChannel;
import com.workflowplatform.core.notification.domain.valueobject.*;
import com.workflowplatform.core.notification.infrastructure.persistence.entity.NotificationChannelJpaEntity;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public final class NotificationChannelJpaMapper {
  public NotificationChannelJpaEntity toEntity(NotificationChannel d) {
    var e = new NotificationChannelJpaEntity();
    e.id = d.id().value();
    e.environmentId = d.environmentId();
    e.name = d.name();
    e.type = d.type().value();
    e.configJson = d.config().value().toString();
    e.createdBy = d.createdBy();
    e.createdAt = d.createdAt();
    e.updatedAt = d.updatedAt();
    return e;
  }

  public NotificationChannel toDomain(NotificationChannelJpaEntity e) {
    return new NotificationChannel(
        NotificationChannelId.of(e.id),
        e.environmentId,
        e.name,
        NotificationChannelType.of(e.type),
        NotificationChannelConfig.of(Map.of()),
        e.createdBy,
        e.createdAt,
        e.updatedAt);
  }
}
