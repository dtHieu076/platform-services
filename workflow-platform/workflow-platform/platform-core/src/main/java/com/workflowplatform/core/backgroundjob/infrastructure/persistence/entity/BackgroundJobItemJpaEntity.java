package com.workflowplatform.core.backgroundjob.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "background_job_items")
public class BackgroundJobItemJpaEntity {
    @Id private UUID id;
    @Column(name = "job_id", nullable = false) private UUID jobId;
    @Column(name = "item_key", nullable = false) private String itemKey;
    @Column(nullable = false) private String status;
    @Column(name = "error_message", columnDefinition = "TEXT") private String errorMessage;
    @Column(name = "processed_at") private Instant processedAt;
    public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
    public UUID getJobId(){return jobId;} public void setJobId(UUID jobId){this.jobId=jobId;}
    public String getItemKey(){return itemKey;} public void setItemKey(String itemKey){this.itemKey=itemKey;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public String getErrorMessage(){return errorMessage;} public void setErrorMessage(String errorMessage){this.errorMessage=errorMessage;}
    public Instant getProcessedAt(){return processedAt;} public void setProcessedAt(Instant processedAt){this.processedAt=processedAt;}
}
