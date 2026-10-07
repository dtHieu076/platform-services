package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "process_instance_variables",
    uniqueConstraints =
        @UniqueConstraint(
            columnNames = {"process_instance_id", "variable_name", "scope_element_instance_key"}))
public class ProcessInstanceVariableJpaEntity {
  @Id private UUID id;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @Column(name = "variable_name", nullable = false)
  private String variableName;

  @Column(name = "scope_element_instance_key")
  private Long scopeElementInstanceKey;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variable_value", columnDefinition = "jsonb")
  private Map<String, Object> value;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  @Column(name = "position", nullable = false)
  private long position;

  public long getPosition() {
    return position;
  }

  public void setPosition(long position) {
    this.position = position;
  }

  public UUID getId() {
    return id;
  }

  public void setId(UUID id) {
    this.id = id;
  }

  public UUID getProcessInstanceId() {
    return processInstanceId;
  }

  public void setProcessInstanceId(UUID processInstanceId) {
    this.processInstanceId = processInstanceId;
  }

  public String getVariableName() {
    return variableName;
  }

  public void setVariableName(String variableName) {
    this.variableName = variableName;
  }

  public Long getScopeElementInstanceKey() {
    return scopeElementInstanceKey;
  }

  public void setScopeElementInstanceKey(Long scopeElementInstanceKey) {
    this.scopeElementInstanceKey = scopeElementInstanceKey;
  }

  public Map<String, Object> getValue() {
    return value;
  }

  public void setValue(Map<String, Object> value) {
    this.value = value;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  public void setUpdatedAt(Instant updatedAt) {
    this.updatedAt = updatedAt;
  }
}
