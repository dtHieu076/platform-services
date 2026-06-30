package com.workflow_platform.core.user.dto;

import lombok.Value;
import java.time.ZonedDateTime;
import java.util.UUID;

@Value
public class UserResponse {
    UUID id;
    String email;
    String displayName;
    String authType;
    String status;
    ZonedDateTime createdAt;
}
