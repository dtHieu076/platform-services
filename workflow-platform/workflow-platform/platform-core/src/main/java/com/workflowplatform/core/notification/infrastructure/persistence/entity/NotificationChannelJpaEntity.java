package com.workflowplatform.core.notification.infrastructure.persistence.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_channels")
public class NotificationChannelJpaEntity {
    @Id public UUID id;
    public UUID environmentId;
    public String name;
    public String type;
    public String configJson;
    public UUID createdBy;
    public Instant createdAt;
    public Instant updatedAt;
}
