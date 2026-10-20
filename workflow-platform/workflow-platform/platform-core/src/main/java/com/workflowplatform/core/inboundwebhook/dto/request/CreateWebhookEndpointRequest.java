package com.workflowplatform.core.inboundwebhook.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record CreateWebhookEndpointRequest(
    @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must not exceed 255 characters")
        String name,
    @Size(max = 2000, message = "Description must not exceed 2000 characters") String description,
    @NotBlank(message = "Provider is required") @Size(max = 50) String provider,
    @NotBlank(message = "Checksum key is required")
        @Size(min = 8, max = 500, message = "Checksum key must be between 8 and 500 characters")
        String checksumKey,
    @NotBlank(message = "Action type is required") @Size(max = 50) String actionType,
    @Size(max = 255) String targetProcessKey,
    @Size(max = 255) String targetMessageName,
    @Size(max = 255) String targetSignalName,
    Map<String, String> payloadMapping,
    List<@Size(max = 45) String> ipAllowlist,
    Integer rateLimitPerMin,
    @NotNull(message = "Owner team is required") UUID ownerTeamId) {

  public CreateWebhookEndpointRequest {
    payloadMapping = payloadMapping == null ? Map.of() : Map.copyOf(payloadMapping);
    ipAllowlist = ipAllowlist == null ? List.of() : List.copyOf(ipAllowlist);
  }
}
