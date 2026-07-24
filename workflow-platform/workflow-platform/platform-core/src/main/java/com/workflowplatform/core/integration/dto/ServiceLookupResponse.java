package com.workflowplatform.core.integration.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceLookupResponse {
    private UUID serviceId;
    private String serviceName; // maps with name
    private String displayName;
}