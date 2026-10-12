package com.workflowplatform.core.processinstance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "instance_token_moves")
@Getter
@Setter
@NoArgsConstructor
public class InstanceTokenMoveEntity {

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

  // ============================================================
  // FACTORY
  // ============================================================

  public static InstanceTokenMoveEntity create(
      UUID processInstanceId,
      Long fromElementInstanceKey,
      String fromElementId,
      String toElementId,
      String moveReason,
      UUID movedBy,
      Instant movedAt) {

    InstanceTokenMoveEntity entity = new InstanceTokenMoveEntity();
    entity.setId(UUID.randomUUID());
    entity.setProcessInstanceId(processInstanceId);
    entity.setFromElementInstanceKey(fromElementInstanceKey);
    entity.setFromElementId(fromElementId);
    entity.setToElementId(toElementId);
    entity.setMoveReason(moveReason);
    entity.setMovedBy(movedBy);
    entity.setMovedAt(movedAt);
    return entity;
  }
}
