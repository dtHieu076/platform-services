package com.workflow_platform.core.service.dto;

import lombok.*;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTopicPermissionsRequest {
    @NotEmpty(message = "Topic IDs list must not be empty")
    private List<UUID> topicIds;
}