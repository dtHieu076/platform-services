package com.workflowplatform.core.usertask.mapper;

import com.workflowplatform.core.usertask.dto.response.UserTaskDetailResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskListItemResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskLookupResponse;
import com.workflowplatform.core.usertask.dto.response.UserTaskVariableResponse;
import com.workflowplatform.core.usertask.entity.UserTaskEntity;
import java.util.List;
import java.util.Map;

public final class UserTaskMapper {

  private UserTaskMapper() {}

  // ============================================================
  // USER TASK
  // ============================================================

  public static UserTaskDetailResponse toDetail(UserTaskEntity entity) {
    if (entity == null) {
      return null;
    }
    return new UserTaskDetailResponse(
        entity.getId(),
        entity.getZeebeUserTaskKey(),
        entity.getProcessInstanceId(),
        entity.getElementInstanceKey(),
        entity.getBpmnElementId(),
        entity.getBpmnProcessId(),
        entity.getState(),
        entity.getAssignee(),
        entity.getCandidateGroups(),
        entity.getCandidateUsers(),
        entity.getVariables(),
        entity.getFormKey(),
        entity.getPriority(),
        entity.getDueDate(),
        entity.getFollowUpDate(),
        entity.getClaimedAt(),
        entity.getCompletedAt(),
        entity.getCreatedAt());
  }

  public static UserTaskListItemResponse toListItem(UserTaskEntity entity) {
    if (entity == null) {
      return null;
    }
    return new UserTaskListItemResponse(
        entity.getId(),
        entity.getZeebeUserTaskKey(),
        entity.getProcessInstanceId(),
        entity.getElementInstanceKey(),
        entity.getBpmnElementId(),
        entity.getBpmnProcessId(),
        entity.getState(),
        entity.getAssignee(),
        entity.getCandidateGroups(),
        entity.getCandidateUsers(),
        entity.getFormKey(),
        entity.getPriority(),
        entity.getDueDate(),
        entity.getFollowUpDate(),
        entity.getClaimedAt(),
        entity.getCompletedAt(),
        entity.getCreatedAt());
  }

  public static UserTaskLookupResponse toLookup(UserTaskEntity entity) {
    if (entity == null) {
      return null;
    }
    return new UserTaskLookupResponse(
        entity.getId(),
        entity.getZeebeUserTaskKey(),
        entity.getProcessInstanceId(),
        entity.getBpmnElementId(),
        entity.getState(),
        entity.getAssignee());
  }

  // ============================================================
  // VARIABLES
  // ============================================================

  public static List<UserTaskVariableResponse> toVariableViews(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return List.of();
    }
    return variables.entrySet().stream()
        .map(entry -> new UserTaskVariableResponse(entry.getKey(), entry.getValue()))
        .toList();
  }
}
