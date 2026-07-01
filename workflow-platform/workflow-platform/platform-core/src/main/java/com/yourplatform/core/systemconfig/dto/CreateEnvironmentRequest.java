package com.yourplatform.core.systemconfig.dto;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateEnvironmentRequest {
    private String name;
    private String displayName;
    private String description;
    private Boolean isProduction;
}
