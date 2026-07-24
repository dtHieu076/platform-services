package com.workflowplatform.core.usertask.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignUserTaskRequest {

    @NotBlank(message = "Assignee cannot be blank")
    private String assignee;

    private String action; // e.g. "claim" / "unclaim"
}