package com.workflowplatform.core.usertask.application.usecase;

import com.workflowplatform.core.usertask.application.command.SyncUserTaskRecordCommand;
import com.workflowplatform.core.usertask.application.mapper.UserTaskDetailViewMapper;
import com.workflowplatform.core.usertask.application.port.in.SyncUserTaskRecordUseCase;
import com.workflowplatform.core.usertask.application.port.out.UserTaskAuditPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import com.workflowplatform.core.usertask.application.port.out.UserTaskRepositoryPort;
import com.workflowplatform.core.usertask.application.view.UserTaskDetailView;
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
import java.util.UUID;

public final class SyncUserTaskRecordHandler implements SyncUserTaskRecordUseCase {
    private final UserTaskEnvironmentPort environments;
    private final UserTaskRepositoryPort repository;
    private final UserTaskAuditPort audit;
    private final UserTaskDetailViewMapper mapper;

    public SyncUserTaskRecordHandler(UserTaskEnvironmentPort environments, UserTaskRepositoryPort repository, UserTaskAuditPort audit, UserTaskDetailViewMapper mapper) {
        this.environments = environments;
        this.repository = repository;
        this.audit = audit;
        this.mapper = mapper;
    }

    @Override
    public UserTaskDetailView execute(SyncUserTaskRecordCommand command) {
        UUID environmentId = environments.resolve(command.environment());
        var task = new UserTask(
            environmentId,
            UserTaskId.of(command.id()),
            ZeebeUserTaskKey.of(command.zeebeUserTaskKey()),
            ProcessInstanceId.of(command.processInstanceId()),
            ElementInstanceKey.of(command.elementInstanceKey()),
            command.bpmnElementId(),
            command.bpmnProcessId(),
            UserTaskState.of(command.state()),
            Assignee.of(command.assignee()),
            command.candidateGroups().stream().map(CandidateGroup::of).toList(),
            command.candidateUsers().stream().map(CandidateUser::of).toList(),
            command.variables(),
            FormKey.of(command.formKey()),
            UserTaskPriority.of(command.priority()),
            command.dueDate(),
            command.followUpDate(),
            command.claimedAt(),
            command.completedAt(),
            command.createdAt());
        var saved = repository.save(task);
        audit.recordSynced(environmentId, saved);
        return mapper.toDetail(saved);
    }
}
