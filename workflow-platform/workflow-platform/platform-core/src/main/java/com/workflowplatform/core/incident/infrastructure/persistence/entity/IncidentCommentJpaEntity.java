package com.workflowplatform.core.incident.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "incident_comments")
public class IncidentCommentJpaEntity {
    @Id private UUID id;
    @Column(name = "incident_id", nullable = false) private UUID incidentId;
    @Column(nullable = false, columnDefinition = "TEXT") private String content;
    @Column(name = "created_by", nullable = false) private UUID createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    public UUID getId(){return id;} public void setId(UUID id){this.id=id;}
    public UUID getIncidentId(){return incidentId;} public void setIncidentId(UUID incidentId){this.incidentId=incidentId;}
    public String getContent(){return content;} public void setContent(String content){this.content=content;}
    public UUID getCreatedBy(){return createdBy;} public void setCreatedBy(UUID createdBy){this.createdBy=createdBy;}
    public Instant getCreatedAt(){return createdAt;} public void setCreatedAt(Instant createdAt){this.createdAt=createdAt;}
}
