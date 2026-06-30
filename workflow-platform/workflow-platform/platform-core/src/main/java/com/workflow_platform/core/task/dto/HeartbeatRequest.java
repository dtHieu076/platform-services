package com.workflow_platform.core.task.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HeartbeatRequest {
    @NotBlank(message = "Worker ID is required")
    private String workerId;
    private List<String> activeTaskIds;
    private Map<String, Object> metadata;
}