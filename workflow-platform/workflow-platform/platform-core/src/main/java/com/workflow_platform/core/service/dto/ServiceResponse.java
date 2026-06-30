package com.workflow_platform.core.service.dto;

import lombok.Value;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Value
public class ServiceResponse {
    UUID id;
    String name;
    String displayName;
    String status;
    String communicationMode;
    String connectionStatus;
    ZonedDateTime lastHeartbeatAt;
    UUID ownerTeamId;
    ZonedDateTime createdAt;
}
