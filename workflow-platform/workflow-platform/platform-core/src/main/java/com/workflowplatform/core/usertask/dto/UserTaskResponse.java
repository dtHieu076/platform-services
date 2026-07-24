package com.workflowplatform.core.usertask.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserTaskResponse {
    private UUID id;
    private Long zeebeUserTaskKey;
    private UUID processInstanceId;
    private Long elementInstanceKey;
    private String bpmnElementId;
    private String bpmnProcessId;
    private String state;
    private String assignee;
    private List<String> candidateGroups;
    private List<String> candidateUsers;
    private Map<String, Object> variables;
    private String formKey;
    private Integer priority;
    private Instant dueDate;
    private Instant followUpDate;
    private Instant claimedAt;
    private Instant completedAt;
    private Instant createdAt;
}