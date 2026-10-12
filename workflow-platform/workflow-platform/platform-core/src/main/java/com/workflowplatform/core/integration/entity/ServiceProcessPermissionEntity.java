package com.workflowplatform.core.integration.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
    name = "service_process_permissions",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uk_svc_process_perm",
            columnNames = {"service_id", "process_definition_id"}),
    indexes = @Index(name = "idx_svc_proc_perm_process_def", columnList = "process_definition_id"))
@Getter
@Setter
@NoArgsConstructor
public class ServiceProcessPermissionEntity {

  @Id private UUID id;

  @Column(name = "service_id", nullable = false)
  private UUID serviceId;

  @Column(name = "process_definition_id", nullable = false)
  private UUID processDefinitionId;

  @Column(name = "granted_at", nullable = false)
  private Instant grantedAt;

  @Column(name = "granted_by")
  private UUID grantedBy;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ServiceProcessPermissionEntity grant(
      UUID serviceId, UUID processDefinitionId, UUID grantedBy, Instant now) {

    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(processDefinitionId, "processDefinitionId");
    Objects.requireNonNull(now, "now");

    ServiceProcessPermissionEntity entity = new ServiceProcessPermissionEntity();
    entity.setId(UUID.randomUUID());
    entity.setServiceId(serviceId);
    entity.setProcessDefinitionId(processDefinitionId);
    entity.setGrantedAt(now);
    entity.setGrantedBy(grantedBy);
    return entity;
  }
}
