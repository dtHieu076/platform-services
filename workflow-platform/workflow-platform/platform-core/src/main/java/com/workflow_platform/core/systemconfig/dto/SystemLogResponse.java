package com.workflow_platform.core.systemconfig.dto;

import lombok.*;
import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemLogResponse {
    private String level;
    private String module;
    private String message;
    private ZonedDateTime timestamp;
    private String traceId;
}