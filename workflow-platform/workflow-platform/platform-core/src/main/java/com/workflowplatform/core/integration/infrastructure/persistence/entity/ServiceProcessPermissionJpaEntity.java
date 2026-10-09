package com.workflowplatform.core.integration.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.*;

@Entity
@Table(
    name = "service_process_permissions",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_svc_process_perm",
            columnNames = {"service_id", "process_definition_id"}),
    indexes = {
      @Index(name = "idx_svc_proc_perm_process_def", columnList = "process_definition_id")
    })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceProcessPermissionJpaEntity {

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "granted_at", nullable = false)
  private Instant grantedAt;

  @Column(name = "granted_by")
  private UUID grantedBy;
}
