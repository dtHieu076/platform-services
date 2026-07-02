package com.yourplatform.core.alert.dto;

import lombok.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationChannelResponse {
    private UUID id;
    private String name;
    private String type;
    private OffsetDateTime createdAt;
}
