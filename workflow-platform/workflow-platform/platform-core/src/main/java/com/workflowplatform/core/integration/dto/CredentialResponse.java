package com.workflowplatform.core.integration.dto;

import lombok.*;
import java.time.Instant;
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
    private Instant expiresAt;
    private Instant issuedAt;
    private String warning;
}
