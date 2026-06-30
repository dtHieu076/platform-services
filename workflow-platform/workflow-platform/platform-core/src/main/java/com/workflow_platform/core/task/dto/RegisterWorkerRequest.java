package com.workflow_platform.core.task.dto;

import lombok.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterWorkerRequest {
    @NotBlank(message = "Worker ID is required")
    private String workerId;
    @NotEmpty(message = "Topic names list must not be empty")
    private List<String> topicNames;
    private Integer maxJobs;
    private Integer lockDurationMs;
}