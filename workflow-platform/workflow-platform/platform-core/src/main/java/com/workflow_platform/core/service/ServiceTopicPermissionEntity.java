package com.workflow_platform.core.service;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "service_topic_permissions")
public class ServiceTopicPermissionEntity extends BaseEntity {
    private UUID serviceId;
    private UUID topicId;
    private UUID grantedBy;
    private ZonedDateTime grantedAt;
    private ZonedDateTime revokedAt;
}
