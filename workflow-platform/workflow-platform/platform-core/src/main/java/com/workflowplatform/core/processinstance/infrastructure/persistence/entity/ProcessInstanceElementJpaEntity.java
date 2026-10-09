package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "process_instance_elements")
@Getter
@Setter
public class ProcessInstanceElementJpaEntity {

  @Id private UUID id;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @Column(name = "element_instance_key", nullable = false)
  private Long elementInstanceKey;

  @Column(name = "element_id", nullable = false)
  private String elementId;

  @Column(name = "element_name")
  private String elementName;

  @Column(name = "element_type", nullable = false)
  private String elementType;

  @Column(name = "state", nullable = false)
  private String state;

  @Column(name = "position", nullable = false)
  private long position;

  @Column(name = "activated_at", nullable = false)
  private Instant activatedAt;

  @Column(name = "completed_at")
  private Instant completedAt;
}
