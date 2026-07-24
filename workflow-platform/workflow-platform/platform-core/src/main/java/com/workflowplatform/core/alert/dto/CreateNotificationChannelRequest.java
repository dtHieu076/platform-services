package com.workflowplatform.core.alert.dto;

import lombok.*;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateNotificationChannelRequest {
    private String name;
    private String type; // email | slack | webhook
    private Map<String, Object> config;
}
