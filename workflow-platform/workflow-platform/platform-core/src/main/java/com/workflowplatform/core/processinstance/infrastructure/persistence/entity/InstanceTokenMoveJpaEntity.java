package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="instance_token_moves")
public class InstanceTokenMoveJpaEntity {
  @Id private UUID id;
  @Column(name="process_instance_id", nullable=false) private UUID processInstanceId;
  @Column(name="from_element_instance_key", nullable=false) private Long fromElementInstanceKey;
  @Column(name="from_element_id", nullable=false) private String fromElementId;
  @Column(name="to_element_id", nullable=false) private String toElementId;
  @Column(name="move_reason", nullable=false, columnDefinition="TEXT") private String moveReason;
  @Column(name="moved_by", nullable=false) private UUID movedBy;
  @Column(name="moved_at", nullable=false) private Instant movedAt;
  public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
  public UUID getProcessInstanceId(){return processInstanceId;} public void setProcessInstanceId(UUID processInstanceId){this.processInstanceId=processInstanceId;}
  public Long getFromElementInstanceKey(){return fromElementInstanceKey;} public void setFromElementInstanceKey(Long fromElementInstanceKey){this.fromElementInstanceKey=fromElementInstanceKey;}
  public String getFromElementId(){return fromElementId;} public void setFromElementId(String fromElementId){this.fromElementId=fromElementId;}
  public String getToElementId(){return toElementId;} public void setToElementId(String toElementId){this.toElementId=toElementId;}
  public String getMoveReason(){return moveReason;} public void setMoveReason(String moveReason){this.moveReason=moveReason;}
  public UUID getMovedBy(){return movedBy;} public void setMovedBy(UUID movedBy){this.movedBy=movedBy;}
  public Instant getMovedAt(){return movedAt;} public void setMovedAt(Instant movedAt){this.movedAt=movedAt;}
}
