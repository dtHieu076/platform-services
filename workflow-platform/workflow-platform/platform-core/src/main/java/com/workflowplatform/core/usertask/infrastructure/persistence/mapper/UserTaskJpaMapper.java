package com.workflowplatform.core.usertask.infrastructure.persistence.mapper;

import com.workflowplatform.core.usertask.domain.model.UserTask;
import com.workflowplatform.core.usertask.domain.valueobject.Assignee;
import com.workflowplatform.core.usertask.domain.valueobject.CandidateGroup;
import com.workflowplatform.core.usertask.domain.valueobject.CandidateUser;
import com.workflowplatform.core.usertask.domain.valueobject.ElementInstanceKey;
import com.workflowplatform.core.usertask.domain.valueobject.FormKey;
import com.workflowplatform.core.usertask.domain.valueobject.ProcessInstanceId;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskId;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskPriority;
import com.workflowplatform.core.usertask.domain.valueobject.UserTaskState;
import com.workflowplatform.core.usertask.domain.valueobject.ZeebeUserTaskKey;
import com.workflowplatform.core.usertask.infrastructure.persistence.entity.UserTaskJpaEntity;
import java.util.List;
import java.util.Map;

public final class UserTaskJpaMapper {
    public UserTask toDomain(UserTaskJpaEntity entity) {
        return new UserTask(
            entity.getEnvironmentId(),
            UserTaskId.of(entity.getId()),
            ZeebeUserTaskKey.of(entity.getZeebeUserTaskKey()),
            ProcessInstanceId.of(entity.getProcessInstanceId()),
            ElementInstanceKey.of(entity.getElementInstanceKey()),
            entity.getBpmnElementId(),
            entity.getBpmnProcessId(),
            UserTaskState.of(entity.getState()),
            Assignee.of(entity.getAssignee()),
            safeList(entity.getCandidateGroups()).stream().map(CandidateGroup::of).toList(),
            safeList(entity.getCandidateUsers()).stream().map(CandidateUser::of).toList(),
            entity.getVariables() == null ? Map.of() : entity.getVariables(),
            FormKey.of(entity.getFormKey()),
            UserTaskPriority.of(entity.getPriority()),
            entity.getDueDate(),
            entity.getFollowUpDate(),
            entity.getClaimedAt(),
            entity.getCompletedAt(),
            entity.getCreatedAt());
    }

    public UserTaskJpaEntity toEntity(UserTask task) {
        var entity = new UserTaskJpaEntity();
        entity.setId(task.id().value());
        entity.setEnvironmentId(task.environmentId());
        entity.setZeebeUserTaskKey(task.zeebeUserTaskKey().value());
        entity.setProcessInstanceId(task.processInstanceId().value());
        entity.setElementInstanceKey(task.elementInstanceKey().value());
        entity.setBpmnElementId(task.bpmnElementId());
        entity.setBpmnProcessId(task.bpmnProcessId());
        entity.setState(task.state().value());
        entity.setAssignee(task.assignee() == null ? null : task.assignee().value());
        entity.setCandidateGroups(task.candidateGroups().stream().map(CandidateGroup::value).toList());
        entity.setCandidateUsers(task.candidateUsers().stream().map(CandidateUser::value).toList());
        entity.setVariables(task.variables());
        entity.setFormKey(task.formKey() == null ? null : task.formKey().value());
        entity.setPriority(task.priority() == null ? null : task.priority().value());
        entity.setDueDate(task.dueDate());
        entity.setFollowUpDate(task.followUpDate());
        entity.setClaimedAt(task.claimedAt());
        entity.setCompletedAt(task.completedAt());
        entity.setCreatedAt(task.createdAt());
        return entity;
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }
}
