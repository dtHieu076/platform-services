package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
@Entity
@Table(name = "service_process_permissions")
public class ServiceProcessPermissionJpaEntity {
    @Id private UUID id;
    @Column(name = "service_id", nullable = false) private UUID serviceId;
    @Column(name = "process_definition_id", nullable = false) private UUID processDefinitionId;
    @Column(name = "granted_at", nullable = false) private Instant grantedAt;
    @Column(name = "granted_by") private UUID grantedBy;
}
