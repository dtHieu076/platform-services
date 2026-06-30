package com.workflow_platform.core.task.dto;

import lombok.*;
import java.time.ZonedDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatResponse {
    private boolean acknowledged;
    private int extendedLocksCount;
    private ZonedDateTime serverTimestamp;
    private Boolean requiresReregister;
}