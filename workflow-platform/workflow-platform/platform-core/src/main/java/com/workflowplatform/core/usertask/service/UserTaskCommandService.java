package com.workflowplatform.core.usertask.service;

import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.usertask.dto.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.dto.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import java.util.UUID;

public interface UserTaskCommandService {

  UserTaskDetailResponse assign(
      UUID environmentId, UUID userTaskId, AssignUserTaskRequest request, ActorPrincipal actor);

  UserTaskDetailResponse claim(UUID environmentId, UUID userTaskId, ActorPrincipal actor);

  UserTaskDetailResponse unclaim(UUID environmentId, UUID userTaskId, ActorPrincipal actor);

  UserTaskDetailResponse complete(
      UUID environmentId, UUID userTaskId, CompleteUserTaskRequest request, ActorPrincipal actor);
}
