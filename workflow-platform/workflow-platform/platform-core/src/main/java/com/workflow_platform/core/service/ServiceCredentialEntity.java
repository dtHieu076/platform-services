package com.workflow_platform.core.service;

import jakarta.persistence.*;
import com.workflow_platform.core.common.base.BaseEntity;
import lombok.Getter;
import lombok.Setter;
import java.time.ZonedDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "service_credentials")
public class ServiceCredentialEntity extends BaseEntity {
    private UUID serviceId;
    private String credentialType;
    private String clientId;
    private String clientSecretHash;
    private String status;
    private ZonedDateTime issuedAt;
    private ZonedDateTime revokedAt;
    private UUID revokedBy;
    private ZonedDateTime lastUsedAt;
    private ZonedDateTime expiresAt;
}
