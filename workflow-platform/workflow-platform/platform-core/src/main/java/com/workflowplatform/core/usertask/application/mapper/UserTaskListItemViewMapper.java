package com.workflowplatform.core.usertask.application.mapper;

import com.workflowplatform.core.usertask.application.view.UserTaskListItemView;
import com.workflowplatform.core.usertask.application.view.UserTaskLookupView;
import com.workflowplatform.core.usertask.domain.model.UserTask;

public final class UserTaskListItemViewMapper {
    public UserTaskListItemView toListItem(UserTask task) {
        return new UserTaskListItemView(
            task.id().value(),
            task.zeebeUserTaskKey().value(),
            task.processInstanceId().value(),
            task.elementInstanceKey().value(),
            task.bpmnElementId(),
            task.bpmnProcessId(),
            task.state().value(),
            task.assignee() == null ? null : task.assignee().value(),
            task.candidateGroups().stream().map(group -> group.value()).toList(),
            task.candidateUsers().stream().map(user -> user.value()).toList(),
            task.formKey() == null ? null : task.formKey().value(),
            task.priority() == null ? null : task.priority().value(),
            task.dueDate(),
            task.followUpDate(),
            task.claimedAt(),
            task.completedAt(),
            task.createdAt());
    }

    public UserTaskLookupView toLookup(UserTask task) {
        return new UserTaskLookupView(
            task.id().value(),
            task.zeebeUserTaskKey().value(),
            task.processInstanceId().value(),
            task.bpmnElementId(),
            task.state().value(),
            task.assignee() == null ? null : task.assignee().value());
    }
}
