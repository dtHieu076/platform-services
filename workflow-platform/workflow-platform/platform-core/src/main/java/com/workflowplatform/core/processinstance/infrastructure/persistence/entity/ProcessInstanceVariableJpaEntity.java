package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(
    name = "process_instance_variables",
    uniqueConstraints =
        @UniqueConstraint(
            columnNames = {"process_instance_id", "variable_name", "scope_element_instance_key"}))
@Getter
@Setter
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
}
