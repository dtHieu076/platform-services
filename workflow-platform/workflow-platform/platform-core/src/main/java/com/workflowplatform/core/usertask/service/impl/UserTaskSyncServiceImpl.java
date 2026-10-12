package com.workflowplatform.core.usertask.service.impl;

import com.workflowplatform.core.usertask.dto.request.SyncUserTaskRecordRequest;
import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import com.workflowplatform.core.usertask.integration.UserTaskAuditPort;
import com.workflowplatform.core.usertask.mapper.UserTaskMapper;
import com.workflowplatform.core.usertask.repository.UserTaskRepository;
import com.workflowplatform.core.usertask.service.UserTaskSyncService;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserTaskSyncServiceImpl implements UserTaskSyncService {

  private final UserTaskRepository repo;
  private final UserTaskAuditPort audit;

  @Override
  public UserTaskDetailResponse syncRecord(SyncUserTaskRecordRequest request) {
    Objects.requireNonNull(request, "request");

    UserTaskEntity entity = new UserTaskEntity();
    entity.setId(request.id());
    entity.setEnvironmentId(request.environmentId());
    entity.setZeebeUserTaskKey(request.zeebeUserTaskKey());
    entity.setProcessInstanceId(request.processInstanceId());
    entity.setElementInstanceKey(request.elementInstanceKey());
    entity.setBpmnElementId(request.bpmnElementId());
    entity.setBpmnProcessId(request.bpmnProcessId());
    entity.setState(request.state());
    entity.setAssignee(request.assignee());
    entity.setCandidateGroups(request.candidateGroups());
    entity.setCandidateUsers(request.candidateUsers());
    entity.setVariables(request.variables());
    entity.setFormKey(request.formKey());
    entity.setPriority(request.priority());
    entity.setDueDate(request.dueDate());
    entity.setFollowUpDate(request.followUpDate());
    entity.setClaimedAt(request.claimedAt());
    entity.setCompletedAt(request.completedAt());
    entity.setCreatedAt(request.createdAt());

    UserTaskEntity saved = repo.save(entity);
    audit.recordSynced(request.environmentId(), saved);

    return UserTaskMapper.toDetail(saved);
  }
}
