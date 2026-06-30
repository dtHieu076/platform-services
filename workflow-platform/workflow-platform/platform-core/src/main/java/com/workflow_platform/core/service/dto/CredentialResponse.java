package com.workflow_platform.core.service.dto;

import lombok.*;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CredentialResponse {
    private UUID credentialId;
    private String credentialType;
    private String clientId;
    private String clientSecret;
    private ZonedDateTime expiresAt;
    private ZonedDateTime issuedAt;
    private String warning;
}