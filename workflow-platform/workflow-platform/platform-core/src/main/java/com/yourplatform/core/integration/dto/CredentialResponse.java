package com.yourplatform.core.integration.dto;

import lombok.*;
import java.time.OffsetDateTime;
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
    private OffsetDateTime expiresAt;
    private OffsetDateTime issuedAt;
    private String warning;
}
