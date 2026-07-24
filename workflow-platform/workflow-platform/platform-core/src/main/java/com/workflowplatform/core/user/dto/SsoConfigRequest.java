package com.workflowplatform.core.user.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SsoConfigRequest {
    private String provider; // oidc | saml
    private String issuerUrl;
    private String clientId;
    private String clientSecret;
    private Boolean enabled;
}
