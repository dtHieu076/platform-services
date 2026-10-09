package com.workflowplatform.core.usertask.interfaces.rest.mapper;

import com.workflowplatform.core.usertask.application.command.AssignUserTaskCommand;
import com.workflowplatform.core.usertask.application.command.CompleteUserTaskCommand;
import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.interfaces.rest.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.ListUserTasksRequest;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class UserTaskRestMapper {
  public ListUserTasksQuery toQuery(String environment, ListUserTasksRequest request) {
    return new ListUserTasksQuery(
        environment,
        request.page() <= 0 ? 1 : request.page(),
        request.pageSize() <= 0 ? 20 : request.pageSize(),
        request.state(),
        request.assignee(),
        request.processInstanceId(),
        request.bpmnProcessId(),
        request.bpmnElementId(),
        request.dueBefore(),
        defaultValue(request.sortBy(), "createdAt"),
        defaultValue(request.sortDir(), "desc"));
  }

  public GetUserTaskByIdQuery toQuery(String environment, UUID id) {
    return new GetUserTaskByIdQuery(environment, id);
  }

  public LookupUserTasksQuery toLookupQuery(
      String environment, UUID processInstanceId, String assignee, String state, int limit) {
    return new LookupUserTasksQuery(environment, processInstanceId, assignee, state, limit);
  }

  public AssignUserTaskCommand toCommand(
      String environment, UUID id, AssignUserTaskRequest request) {
    return new AssignUserTaskCommand(environment, id, request.assignee(), request.reason());
  }

  public CompleteUserTaskCommand toCommand(
      String environment, UUID id, CompleteUserTaskRequest request) {
    return new CompleteUserTaskCommand(
        environment, id, request.variables(), request.action(), request.reason());
  }

  private String defaultValue(String value, String defaultValue) {
    return value == null || value.isBlank() ? defaultValue : value;
  }
}
