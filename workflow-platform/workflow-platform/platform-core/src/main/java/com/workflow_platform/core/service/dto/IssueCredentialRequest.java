package com.workflow_platform.core.service.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IssueCredentialRequest {
    @NotBlank(message = "Credential type is required")
    private String credentialType;
    private Integer expiresInDays;
    @Builder.Default
    private boolean revokeExisting = false;
}