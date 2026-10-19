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
@Table(name = "element_instance_projection")
@Getter
@Setter
@NoArgsConstructor
public class ProcessInstanceElementEntity {

  public static final String STATE_ACTIVE = "active";
  public static final String STATE_COMPLETED = "completed";
  public static final String STATE_TERMINATED = "terminated";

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

  @Column(name = "state", nullable = false, length = 50)
  private String state;

  @Column(name = "position", nullable = false)
  private long position;

  @Column(name = "activated_at", nullable = false)
  private Instant activatedAt;

  @Column(name = "completed_at")
  private Instant completedAt;

  // ============================================================
  // FACTORY
  // ============================================================

  public static ProcessInstanceElementEntity create(
      UUID processInstanceId,
      Long elementInstanceKey,
      String elementId,
      String elementName,
      String elementType,
      String state,
      Instant activatedAt,
      Instant completedAt,
      long position) {

    ProcessInstanceElementEntity entity = new ProcessInstanceElementEntity();
    entity.setId(UUID.randomUUID());
    entity.setProcessInstanceId(processInstanceId);
    entity.setElementInstanceKey(elementInstanceKey);
    entity.setElementId(elementId);
    entity.setElementName(elementName);
    entity.setElementType(elementType);
    entity.setState(state);
    entity.setActivatedAt(activatedAt);
    entity.setCompletedAt(completedAt);
    entity.setPosition(position);
    return entity;
  }

  // ============================================================
  // BUSINESS METHODS
  // ============================================================

  public void activate(Instant at) {
    if (STATE_ACTIVE.equals(this.state) && this.activatedAt != null) {
      return;
    }
    this.state = STATE_ACTIVE;
    this.activatedAt = this.activatedAt == null ? at : this.activatedAt;
  }

  public void complete(Instant at) {
    this.state = STATE_COMPLETED;
    this.activatedAt = this.activatedAt == null ? at : this.activatedAt;
    this.completedAt = at;
  }

  public void terminate(Instant at) {
    this.state = STATE_TERMINATED;
    this.activatedAt = this.activatedAt == null ? at : this.activatedAt;
    this.completedAt = at;
  }

  public boolean isActive() {
    return STATE_ACTIVE.equals(this.state);
  }
}
