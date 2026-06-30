package com.workflow_platform.core.alert.dto;

import lombok.*;
import jakarta.validation.constraints.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateNotificationChannelRequest {
    @NotBlank(message = "Channel name is required")
    private String name;
    @NotBlank(message = "Channel type is required")
    private String channelType;
    @NotBlank(message = "Channel config JSON string is required")
    private String config;
    @Builder.Default
    private boolean isEnabled = true;
}