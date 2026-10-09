package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "instance_token_moves")
@Getter
@Setter
public class InstanceTokenMoveJpaEntity {

  @Id private UUID id;

  @Column(name = "process_instance_id", nullable = false)
  private UUID processInstanceId;

  @Column(name = "from_element_instance_key", nullable = false)
  private Long fromElementInstanceKey;

  @Column(name = "from_element_id", nullable = false)
  private String fromElementId;

  @Column(name = "to_element_id", nullable = false)
  private String toElementId;

  @Column(name = "move_reason", nullable = false, columnDefinition = "TEXT")
  private String moveReason;

  @Column(name = "moved_by", nullable = false)
  private UUID movedBy;

  @Column(name = "moved_at", nullable = false)
  private Instant movedAt;
}
