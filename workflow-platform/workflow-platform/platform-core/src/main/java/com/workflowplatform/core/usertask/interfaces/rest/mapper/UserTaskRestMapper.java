package com.workflowplatform.core.usertask.interfaces.rest.mapper;

import com.workflowplatform.core.usertask.application.command.AssignUserTaskCommand;
import com.workflowplatform.core.usertask.application.command.CompleteUserTaskCommand;
import com.workflowplatform.core.usertask.application.query.GetUserTaskByIdQuery;
import com.workflowplatform.core.usertask.application.query.ListUserTasksQuery;
import com.workflowplatform.core.usertask.application.query.LookupUserTasksQuery;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.application.view.UserTaskListItemView;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import com.workflowplatform.core.usertask.application.view.UserTaskPageView;
import com.workflowplatform.core.usertask.application.view.UserTaskVariableView;
import com.workflowplatform.core.usertask.interfaces.rest.request.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.interfaces.rest.request.ListUserTasksRequest;
import com.workflowplatform.core.usertask.interfaces.rest.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.interfaces.rest.response.UserTaskListItemResponse;
import com.workflowplatform.core.usertask.interfaces.rest.response.UserTaskLookupResponse;
import com.workflowplatform.core.usertask.interfaces.rest.response.UserTaskPageResponse;
import com.workflowplatform.core.usertask.interfaces.rest.response.UserTaskVariableResponse;
import java.util.UUID;

public final class UserTaskRestMapper {
    public ListUserTasksQuery toQuery(String environment, ListUserTasksRequest request) {
        return new ListUserTasksQuery(environment, request.page() <= 0 ? 1 : request.page(), request.pageSize() <= 0 ? 20 : request.pageSize(),
            request.state(), request.assignee(), request.processInstanceId(), request.bpmnProcessId(), request.bpmnElementId(), request.dueBefore(),
            defaultValue(request.sortBy(), "createdAt"), defaultValue(request.sortDir(), "desc"));
    }

    public GetUserTaskByIdQuery toQuery(String environment, UUID id) {
        return new GetUserTaskByIdQuery(environment, id);
    }

    public LookupUserTasksQuery toLookupQuery(String environment, UUID processInstanceId, String assignee, String state, int limit) {
        return new LookupUserTasksQuery(environment, processInstanceId, assignee, state, limit);
    }

    public AssignUserTaskCommand toCommand(String environment, UUID id, AssignUserTaskRequest request) {
        return new AssignUserTaskCommand(environment, id, request.assignee(), request.reason());
    }

    public CompleteUserTaskCommand toCommand(String environment, UUID id, CompleteUserTaskRequest request) {
        return new CompleteUserTaskCommand(environment, id, request.variables(), request.action(), request.reason());
    }

    public UserTaskPageResponse toResponse(UserTaskPageView view) {
        return new UserTaskPageResponse(view.items().stream().map(this::toResponse).toList(), view.totalItems(), view.page(), view.pageSize());
    }

    public UserTaskListItemResponse toResponse(UserTaskListItemView view) {
        return new UserTaskListItemResponse(view.id(), view.zeebeUserTaskKey(), view.processInstanceId(), view.elementInstanceKey(),
            view.bpmnElementId(), view.bpmnProcessId(), view.state(), view.assignee(), view.candidateGroups(), view.candidateUsers(),
            view.formKey(), view.priority(), view.dueDate(), view.followUpDate(), view.claimedAt(), view.completedAt(), view.createdAt());
    }

    public UserTaskDetailResponse toResponse(UserTaskDetailView view) {
        return new UserTaskDetailResponse(view.id(), view.zeebeUserTaskKey(), view.processInstanceId(), view.elementInstanceKey(),
            view.bpmnElementId(), view.bpmnProcessId(), view.state(), view.assignee(), view.candidateGroups(), view.candidateUsers(),
            view.variables(), view.formKey(), view.priority(), view.dueDate(), view.followUpDate(), view.claimedAt(), view.completedAt(), view.createdAt());
    }

    public UserTaskLookupResponse toResponse(UserTaskLookupView view) {
        return new UserTaskLookupResponse(view.id(), view.zeebeUserTaskKey(), view.processInstanceId(), view.bpmnElementId(), view.state(), view.assignee());
    }

    public UserTaskVariableResponse toResponse(UserTaskVariableView view) {
        return new UserTaskVariableResponse(view.name(), view.value());
    }

    private String defaultValue(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }
}
