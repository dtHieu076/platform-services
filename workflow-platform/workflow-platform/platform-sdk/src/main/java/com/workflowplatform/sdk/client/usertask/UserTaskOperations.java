package com.workflowplatform.sdk.client.usertask;

import com.workflowplatform.sdk.dto.usertask.AssignUserTaskRequest;
import com.workflowplatform.sdk.dto.usertask.CompleteUserTaskRequest;
import com.workflowplatform.sdk.dto.usertask.UserTaskResponse;
import java.util.List;

public interface UserTaskOperations {

    UserTaskResponse getByZeebeKey(long userTaskKey);

    List<UserTaskResponse> list(String assignee, String candidateGroup, String bpmnProcessId, String state);

    UserTaskResponse claim(long userTaskKey, AssignUserTaskRequest request);

    UserTaskResponse unclaim(long userTaskKey, AssignUserTaskRequest request);

    UserTaskResponse complete(long userTaskKey, CompleteUserTaskRequest request);
}