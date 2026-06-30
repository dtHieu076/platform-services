package com.workflow_platform.core.user.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfigureSsoRequest {
    @NotBlank(message = "Issuer URL is required")
    private String issuerUrl;
    @NotBlank(message = "Client ID is required")
    private String clientId;
    @NotBlank(message = "Client Secret is required")
    private String clientSecret;
}