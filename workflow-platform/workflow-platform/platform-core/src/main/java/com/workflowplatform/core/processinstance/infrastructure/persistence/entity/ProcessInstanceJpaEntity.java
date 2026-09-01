package com.workflowplatform.core.processinstance.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "process_instances")
public class ProcessInstanceJpaEntity {
  @Id private UUID id;
  @Column(name="environment_id", nullable=false) private UUID environmentId;
  @Column(name="process_definition_id", nullable=false) private UUID processDefinitionId;
  @Column(name="process_version", nullable=false) private int processVersion;
  @Column(name="process_key", nullable=false) private String processKey;
  @Column(name="business_key") private String businessKey;
  @Column(name="zeebe_process_instance_key", nullable=false, unique=true) private Long zeebeProcessInstanceKey;
  @Column(nullable=false) private String status;
  @Column(name="started_by_type", nullable=false) private String startedByType;
  @Column(name="started_by_user_id") private UUID startedByUserId;
  @Column(name="started_by_service_id") private UUID startedByServiceId;
  @Column(name="start_time", nullable=false) private Instant startTime;
  @Column(name="end_time") private Instant endTime;
  @Column(name="terminate_reason", columnDefinition="TEXT") private String terminateReason;
  @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition="jsonb") private Map<String,Object> variables;
  public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
  public UUID getEnvironmentId(){return environmentId;} public void setEnvironmentId(UUID environmentId){this.environmentId=environmentId;}
  public UUID getProcessDefinitionId(){return processDefinitionId;} public void setProcessDefinitionId(UUID processDefinitionId){this.processDefinitionId=processDefinitionId;}
  public int getProcessVersion(){return processVersion;} public void setProcessVersion(int processVersion){this.processVersion=processVersion;}
  public String getProcessKey(){return processKey;} public void setProcessKey(String processKey){this.processKey=processKey;}
  public String getBusinessKey(){return businessKey;} public void setBusinessKey(String businessKey){this.businessKey=businessKey;}
  public Long getZeebeProcessInstanceKey(){return zeebeProcessInstanceKey;} public void setZeebeProcessInstanceKey(Long zeebeProcessInstanceKey){this.zeebeProcessInstanceKey=zeebeProcessInstanceKey;}
  public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
  public String getStartedByType(){return startedByType;} public void setStartedByType(String startedByType){this.startedByType=startedByType;}
  public UUID getStartedByUserId(){return startedByUserId;} public void setStartedByUserId(UUID startedByUserId){this.startedByUserId=startedByUserId;}
  public UUID getStartedByServiceId(){return startedByServiceId;} public void setStartedByServiceId(UUID startedByServiceId){this.startedByServiceId=startedByServiceId;}
  public Instant getStartTime(){return startTime;} public void setStartTime(Instant startTime){this.startTime=startTime;}
  public Instant getEndTime(){return endTime;} public void setEndTime(Instant endTime){this.endTime=endTime;}
  public String getTerminateReason(){return terminateReason;} public void setTerminateReason(String terminateReason){this.terminateReason=terminateReason;}
  public Map<String,Object> getVariables(){return variables;} public void setVariables(Map<String,Object> variables){this.variables=variables;}
}
