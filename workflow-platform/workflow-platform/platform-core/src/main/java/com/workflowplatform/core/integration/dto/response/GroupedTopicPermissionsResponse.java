package com.workflowplatform.core.integration.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Cấu trúc cây process → topic dùng cho màn "Quyền Topic" trên service detail.
 *
 * <p>{@link ProcessGroup#topics()} chứa TẤT CẢ topic mà process tham chiếu (kể cả chưa cấp quyền).
 * {@code permission == null} nghĩa là chưa cấp.
 */
public record GroupedTopicPermissionsResponse(
    List<ProcessGroup> processes, List<OrphanGroup> orphans) {

  public GroupedTopicPermissionsResponse {
    processes = processes == null ? List.of() : List.copyOf(processes);
    orphans = orphans == null ? List.of() : List.copyOf(orphans);
  }

  public record ProcessGroup(
      UUID processDefinitionId,
      String processKey,
      String processName,
      String processStatus,
      UUID ownerTeamId,
      String ownerTeamName,
      int latestVersion,
      int totalTopics,
      int grantedTopics,
      List<TopicItem> topics) {

    public ProcessGroup {
      topics = topics == null ? List.of() : List.copyOf(topics);
    }
  }

  public record TopicItem(
      UUID topicId,
      String topicName,
      List<ServiceTaskRef> serviceTasks,
      PermissionEntry permission,
      Long workerCount) {

    public TopicItem {
      serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
    }
  }

  public record ServiceTaskRef(String elementId, String elementName) {}

  public record PermissionEntry(
      UUID permissionId, Instant grantedAt, UUID grantedBy, Instant revokedAt, UUID revokedBy) {}

  public record OrphanGroup(
      UUID topicId, String topicName, PermissionEntry permission, Long workerCount) {}
}
