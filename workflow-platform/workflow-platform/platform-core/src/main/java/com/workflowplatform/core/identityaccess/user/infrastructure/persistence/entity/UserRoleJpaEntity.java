package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="user_roles") public class UserRoleJpaEntity { @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id; private java.util.UUID userId; private String roleName; public UUID getId(){return id;} public void setId(UUID id){this.id=id;} public java.util.UUID getUserId(){return userId;} public void setUserId(java.util.UUID userId){this.userId=userId;} public String getRoleName(){return roleName;} public void setRoleName(String roleName){this.roleName=roleName;} }
