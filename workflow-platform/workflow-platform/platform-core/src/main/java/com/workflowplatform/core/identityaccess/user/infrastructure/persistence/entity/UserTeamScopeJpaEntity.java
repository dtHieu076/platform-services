package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="user_team_scopes") public class UserTeamScopeJpaEntity { @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id; private java.util.UUID userId; private java.util.UUID teamId; public UUID getId(){return id;} public void setId(UUID id){this.id=id;} public java.util.UUID getUserId(){return userId;} public void setUserId(java.util.UUID userId){this.userId=userId;} public java.util.UUID getTeamId(){return teamId;} public void setTeamId(java.util.UUID teamId){this.teamId=teamId;} }
