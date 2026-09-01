package com.workflowplatform.core.usertask.domain.model;

import com.workflowplatform.core.usertask.domain.valueobject.Assignee;
import com.workflowplatform.core.usertask.domain.valueobject.CandidateGroup;
import com.workflowplatform.core.usertask.domain.valueobject.CandidateUser;
import com.workflowplatform.core.usertask.domain.valueobject.ElementInstanceKey;
import com.workflowplatform.core.usertask.domain.valueobject.FormKey;
import com.workflowplatform.core.usertask.domain.valueobject.ProcessInstanceId;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskAction;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskId;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskPriority;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskState;
import com.workflowplatform.core.usertask.domain.valueobject.ZeebeUserTaskKey;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record UserTask(
    UUID environmentId,
    UserTaskId id,
    ZeebeUserTaskKey zeebeUserTaskKey,
    ProcessInstanceId processInstanceId,
    ElementInstanceKey elementInstanceKey,
    String bpmnElementId,
    String bpmnProcessId,
    UserTaskState state,
    Assignee assignee,
    List<CandidateGroup> candidateGroups,
    List<CandidateUser> candidateUsers,
    Map<String, Object> variables,
    FormKey formKey,
    UserTaskPriority priority,
    Instant dueDate,
    Instant followUpDate,
    Instant claimedAt,
    Instant completedAt,
    Instant createdAt) {

    public UserTask {
        candidateGroups = candidateGroups == null ? List.of() : List.copyOf(candidateGroups);
        candidateUsers = candidateUsers == null ? List.of() : List.copyOf(candidateUsers);
        variables = variables == null ? Map.of() : Map.copyOf(variables);
    }

    public UserTask assignTo(Assignee nextAssignee, Instant claimedAt) {
        return new UserTask(environmentId, id, zeebeUserTaskKey, processInstanceId, elementInstanceKey, bpmnElementId, bpmnProcessId,
            UserTaskState.of("assigned"), nextAssignee, candidateGroups, candidateUsers, variables, formKey, priority, dueDate, followUpDate,
            claimedAt, completedAt, createdAt);
    }

    public UserTask claimBy(Assignee claimer, Instant claimedAt) {
        return assignTo(claimer, claimedAt);
    }

    public UserTask unclaim() {
        return new UserTask(environmentId, id, zeebeUserTaskKey, processInstanceId, elementInstanceKey, bpmnElementId, bpmnProcessId,
            UserTaskState.of("created"), null, candidateGroups, candidateUsers, variables, formKey, priority, dueDate, followUpDate,
            null, completedAt, createdAt);
    }

    public UserTask complete(Map<String, Object> nextVariables, UserTaskAction action, Instant completedAt) {
        return new UserTask(environmentId, id, zeebeUserTaskKey, processInstanceId, elementInstanceKey, bpmnElementId, bpmnProcessId,
            UserTaskState.of("completed"), assignee, candidateGroups, candidateUsers, nextVariables, formKey, priority, dueDate, followUpDate,
            claimedAt, completedAt, createdAt);
    }
}
