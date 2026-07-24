package com.workflowplatform.core.integration.dto;

import lombok.*;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTopicPermissionsRequest {
    private List<UUID> topicIds;
}
