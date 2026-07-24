package com.workflowplatform.core.usertask;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.usertask.dto.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.dto.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.dto.UserTaskResponse;

import java.util.UUID;

public interface UserTaskService {

    UserTaskResponse getByZeebeKey(String environment, long userTaskKey);

    PageResponse<UserTaskResponse> list(
            String environment, Integer page, Integer pageSize,
            String assignee, String candidateGroup, String bpmnProcessId, String state
    );

    UserTaskResponse claim(String environment, long userTaskKey, AssignUserTaskRequest request);

    UserTaskResponse unclaim(String environment, long userTaskKey, AssignUserTaskRequest request);

    UserTaskResponse complete(String environment, long userTaskKey, CompleteUserTaskRequest request);
}