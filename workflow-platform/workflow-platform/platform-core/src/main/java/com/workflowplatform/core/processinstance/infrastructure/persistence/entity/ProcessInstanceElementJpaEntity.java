package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="process_instance_elements")
public class ProcessInstanceElementJpaEntity {
  @Id private UUID id;
  @Column(name="process_instance_id", nullable=false) private UUID processInstanceId;
  @Column(name="element_instance_key", nullable=false) private Long elementInstanceKey;
  @Column(name="element_id", nullable=false) private String elementId;
  @Column(name="element_name") private String elementName;
  @Column(name="element_type", nullable=false) private String elementType;
  @Column(nullable=false) private String state;
  @Column(name="activated_at") private Instant activatedAt;
  @Column(name="completed_at") private Instant completedAt;
  public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
  public UUID getProcessInstanceId(){return processInstanceId;} public void setProcessInstanceId(UUID processInstanceId){this.processInstanceId=processInstanceId;}
  public Long getElementInstanceKey(){return elementInstanceKey;} public void setElementInstanceKey(Long elementInstanceKey){this.elementInstanceKey=elementInstanceKey;}
  public String getElementId(){return elementId;} public void setElementId(String elementId){this.elementId=elementId;}
  public String getElementName(){return elementName;} public void setElementName(String elementName){this.elementName=elementName;}
  public String getElementType(){return elementType;} public void setElementType(String elementType){this.elementType=elementType;}
  public String getState(){return state;} public void setState(String state){this.state=state;}
  public Instant getActivatedAt(){return activatedAt;} public void setActivatedAt(Instant activatedAt){this.activatedAt=activatedAt;}
  public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant completedAt){this.completedAt=completedAt;}
}
