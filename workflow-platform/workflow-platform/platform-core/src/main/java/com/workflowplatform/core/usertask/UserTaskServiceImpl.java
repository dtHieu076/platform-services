package com.workflowplatform.core.usertask;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.common.scope.ScopeGuard;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.processdefinition.ProcessDefinitionEntity;
import com.workflowplatform.core.processdefinition.ProcessDefinitionRepository;
import com.workflowplatform.core.processinstance.ProcessInstanceEntity;
import com.workflowplatform.core.processinstance.ProcessInstanceRepository;
import com.workflowplatform.core.usertask.dto.AssignUserTaskRequest;
import com.workflowplatform.core.usertask.dto.CompleteUserTaskRequest;
import com.workflowplatform.core.usertask.dto.UserTaskResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserTaskServiceImpl implements UserTaskService {

    private final UserTaskRepository userTaskRepository;
    private final ProcessInstanceRepository processInstanceRepository;
    private final ProcessDefinitionRepository processDefinitionRepository;
    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final ScopeGuard scopeGuard;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Override
    @Transactional(readOnly = true)
    public UserTaskResponse getByZeebeKey(String environment, long userTaskKey) {
        // Step 1: Resolve targeted environment context UUID.
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Fetch the user task shadow record or fail.
        UserTaskEntity entity = userTaskRepository.findByZeebeUserTaskKey(userTaskKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "User task not found"));

        // Step 3: Enforce ownership team scope check.
        assertInScope(entity);

        return toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserTaskResponse> list(
            String environment, Integer page, Integer pageSize,
            String assignee, String candidateGroup, String bpmnProcessId, String state) {
        // Step 1: Resolve targeted environment context UUID.
        UUID environmentId = environmentResolver.resolve(environment);

        // Step 2: Resolve target states filter list.
        List<String> states = (state == null || state.isBlank()) 
                ? List.of("created", "claimed") 
                : Arrays.asList(state.split(","));

        // Step 3: Fetch the paginated and mapped user task responses.
        var pageResult = userTaskRepository.searchUserTasks(
                environmentId, assignee, candidateGroup, states, null, bpmnProcessId, null,
                PageRequest.of(page - 1, pageSize));

        return PageResponse.fromPage(pageResult, this::toResponse);
    }

    @Override
    @Transactional
    public UserTaskResponse claim(String environment, long userTaskKey, AssignUserTaskRequest request) {
        // Step 1: Resolve targeted environment context UUID and load entity.
        UUID environmentId = environmentResolver.resolve(environment);
        UserTaskEntity entity = userTaskRepository.findByZeebeUserTaskKey(userTaskKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "User task not found"));
        assertInScope(entity);

        // Step 2: Guard task state is created.
        if (!"created".equals(entity.getState())) {
            throw BusinessException.of(ErrorCode.JOB_LOCKED_BY_OTHER, "Task is already claimed or completed");
        }

        // Step 3: Dispatch native assign command with allowOverride = false (simulates claim).
        zeebeCommandService.assignUserTask(userTaskKey, request.getAssignee(), false, request.getAction());

        // Step 4: Record the administrative transaction to system audit trail.
        auditLogWriter.write(environmentId, "usertask.claim", "user_task", String.valueOf(userTaskKey),
                entity.getBpmnElementId(), Map.of("state", "created"), Map.of("state", "claimed", "assignee", request.getAssignee()),
                null);

        return toResponse(entity);
    }

    @Override
    @Transactional
    public UserTaskResponse unclaim(String environment, long userTaskKey, AssignUserTaskRequest request) {
        // Step 1: Resolve targeted environment context UUID and load entity.
        UUID environmentId = environmentResolver.resolve(environment);
        UserTaskEntity entity = userTaskRepository.findByZeebeUserTaskKey(userTaskKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "User task not found"));
        assertInScope(entity);

        // Step 2: Guard task state is claimed.
        if (!"claimed".equals(entity.getState())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Task is not claimed");
        }

        // Step 3: Dispatch native assign command with an empty assignee string (simulates unclaim).
        zeebeCommandService.unassignUserTask(userTaskKey, request.getAction());

        // Step 4: Record the administrative transaction to system audit trail.
        auditLogWriter.write(environmentId, "usertask.unclaim", "user_task", String.valueOf(userTaskKey),
                entity.getBpmnElementId(), Map.of("state", "claimed"), Map.of("state", "created"),
                null);

        return toResponse(entity);
    }

    @Override
    @Transactional
    public UserTaskResponse complete(String environment, long userTaskKey, CompleteUserTaskRequest request) {
        // Step 1: Resolve targeted environment context UUID and load entity.
        UUID environmentId = environmentResolver.resolve(environment);
        UserTaskEntity entity = userTaskRepository.findByZeebeUserTaskKey(userTaskKey)
                .orElseThrow(() -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, "User task not found"));
        assertInScope(entity);

        // Step 2: Guard task state is claimed.
        if (!"claimed".equals(entity.getState())) {
            throw BusinessException.of(ErrorCode.INSTANCE_NOT_RUNNING, "Task must be claimed before completion");
        }

        // Step 3: Dispatch native complete command with variables.
        zeebeCommandService.completeUserTask(userTaskKey, request.getVariables(), request.getAction());

        // Step 4: Record the administrative transaction to system audit trail.
        auditLogWriter.write(environmentId, "usertask.complete", "user_task", String.valueOf(userTaskKey),
                entity.getBpmnElementId(), Map.of("state", "claimed"), Map.of("state", "completed", "variables", request.getVariables()),
                null);

        return toResponse(entity);
    }

    private void assertInScope(UserTaskEntity entity) {
        // Step 1: Fetch parent ProcessInstance.
        ProcessInstanceEntity pi = processInstanceRepository.findById(entity.getProcessInstanceId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.INSTANCE_NOT_FOUND));
        ProcessDefinitionEntity pd = processDefinitionRepository.findById(pi.getProcessDefinitionId())
                .orElseThrow(() -> BusinessException.of(ErrorCode.PROCESS_NOT_FOUND));
        
        // Step 2: Enforce scope-guard assertion.
        scopeGuard.assertInScope(authContextService.requireCurrentUser(), pd.getOwnerTeamId());
    }

    private UserTaskResponse toResponse(UserTaskEntity entity) {
        return UserTaskResponse.builder()
                .id(entity.getId())
                .zeebeUserTaskKey(entity.getZeebeUserTaskKey())
                .processInstanceId(entity.getProcessInstanceId())
                .elementInstanceKey(entity.getElementInstanceKey())
                .bpmnElementId(entity.getBpmnElementId())
                .bpmnProcessId(entity.getBpmnProcessId())
                .state(entity.getState())
                .assignee(entity.getAssignee())
                .candidateGroups(entity.getCandidateGroups())
                .candidateUsers(entity.getCandidateUsers())
                .variables(entity.getVariables())
                .formKey(entity.getFormKey())
                .priority(entity.getPriority())
                .dueDate(entity.getDueDate())
                .followUpDate(entity.getFollowUpDate())
                .claimedAt(entity.getClaimedAt())
                .completedAt(entity.getCompletedAt())
                .createdAt(entity.getCreatedAt())
                .build();
    }
}