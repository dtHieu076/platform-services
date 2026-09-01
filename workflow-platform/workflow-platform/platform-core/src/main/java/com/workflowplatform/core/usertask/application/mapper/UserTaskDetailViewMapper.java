package com.workflowplatform.core.usertask.application.mapper;

import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
import com.workflowplatform.core.usertask.domain.model.UserTask;

public final class UserTaskDetailViewMapper {
    public UserTaskDetailView toDetail(UserTask task) {
        return new UserTaskDetailView(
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
            task.variables(),
            task.formKey() == null ? null : task.formKey().value(),
            task.priority() == null ? null : task.priority().value(),
            task.dueDate(),
            task.followUpDate(),
            task.claimedAt(),
            task.completedAt(),
            task.createdAt());
    }
}
