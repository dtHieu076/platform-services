package com.workflowplatform.core.alert.dto;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationChannelResponse {
    private UUID id;
    private String name;
    private String type;
    private Instant createdAt;
}
