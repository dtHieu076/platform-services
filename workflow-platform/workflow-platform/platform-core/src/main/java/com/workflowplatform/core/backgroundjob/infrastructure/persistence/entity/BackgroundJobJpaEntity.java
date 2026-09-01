package com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "background_jobs")
public class BackgroundJobJpaEntity {
    @Id private UUID id;
    @Column(name = "job_type", nullable = false) private String jobType;
    @Column(nullable = false) private String status;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb") private Map<String,Object> payload;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb") private Map<String,Object> result;
    @Column(name = "error_message", columnDefinition = "TEXT") private String errorMessage;
    @Column(name = "matched_count") private Integer matchedCount;
    @Column(name = "affected_count") private Integer affectedCount;
    @Column(name = "failed_count") private Integer failedCount;
    @Column(name = "processed_count") private Integer processedCount;
    @Column(name = "created_by") private UUID createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "started_at") private Instant startedAt;
    @Column(name = "completed_at") private Instant completedAt;

    public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
    public String getJobType(){return jobType;} public void setJobType(String jobType){this.jobType=jobType;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public Map<String,Object> getPayload(){return payload;} public void setPayload(Map<String,Object> payload){this.payload=payload;}
    public Map<String,Object> getResult(){return result;} public void setResult(Map<String,Object> result){this.result=result;}
    public String getErrorMessage(){return errorMessage;} public void setErrorMessage(String errorMessage){this.errorMessage=errorMessage;}
    public Integer getMatchedCount(){return matchedCount;} public void setMatchedCount(Integer matchedCount){this.matchedCount=matchedCount;}
    public Integer getAffectedCount(){return affectedCount;} public void setAffectedCount(Integer affectedCount){this.affectedCount=affectedCount;}
    public Integer getFailedCount(){return failedCount;} public void setFailedCount(Integer failedCount){this.failedCount=failedCount;}
    public Integer getProcessedCount(){return processedCount;} public void setProcessedCount(Integer processedCount){this.processedCount=processedCount;}
    public UUID getCreatedBy(){return createdBy;} public void setCreatedBy(UUID createdBy){this.createdBy=createdBy;}
    public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant createdAt){this.createdAt=createdAt;}
    public Instant getStartedAt(){return startedAt;} public void setStartedAt(Instant startedAt){this.startedAt=startedAt;}
    public Instant getCompletedAt(){return completedAt;} public void setCompletedAt(Instant completedAt){this.completedAt=completedAt;}
}
