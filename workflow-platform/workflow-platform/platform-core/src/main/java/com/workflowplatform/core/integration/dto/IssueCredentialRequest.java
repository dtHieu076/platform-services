package com.workflowplatform.core.integration.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueCredentialRequest {
    private String credentialType; // api_key | oauth2_client
    private Integer expiresInDays;
    private Boolean revokeExisting;
}
