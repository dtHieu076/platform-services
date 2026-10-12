package com.workflowplatform.core.usertask.service;

import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.usertask.dto.request.ListUserTasksRequest;
import com.workflowplatform.core.usertask.dto.request.LookupUserTasksRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskLookupResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskPageResponse;
import java.util.List;
import java.util.UUID;

public interface UserTaskQueryService {

  UserTaskPageResponse list(UUID environmentId, ListUserTasksRequest request, ActorPrincipal actor);

  UserTaskDetailResponse detail(UUID environmentId, UUID userTaskId, ActorPrincipal actor);

  List<UserTaskLookupResponse> lookup(
      UUID environmentId, LookupUserTasksRequest request, ActorPrincipal actor);
}
