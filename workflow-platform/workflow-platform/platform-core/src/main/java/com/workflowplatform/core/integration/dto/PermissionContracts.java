package com.workflowplatform.core.integration.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class PermissionContracts {

    private PermissionContracts() {
    }

    // ============================================================
    // REQUESTS
    // ============================================================

    public record BulkGrantTopicPermissionsRequest(
            @NotEmpty(message = "topicIds must not be empty") @Size(max = 100, message = "topicIds must not exceed 100 items per request") @NotNull Set<UUID> topicIds) {
        public BulkGrantTopicPermissionsRequest {
            topicIds = topicIds == null ? Set.of() : Set.copyOf(topicIds);
        }
    }

    public record ReplaceServiceProcessPermissionsRequest(
            Set<UUID> processDefinitionIds, String reason) {
        public ReplaceServiceProcessPermissionsRequest {
            processDefinitionIds = processDefinitionIds == null ? Set.of() : Set.copyOf(processDefinitionIds);
        }
    }

    public record ReplaceServiceTopicPermissionsRequest(Set<String> topicNames, String reason) {
        public ReplaceServiceTopicPermissionsRequest {
            topicNames = topicNames == null ? Set.of() : Set.copyOf(topicNames);
        }
    }

    // ============================================================
    // RESPONSES — PROCESS PERMISSION
    // ============================================================

    public record ServiceProcessPermissionResponse(
            UUID id,
            UUID serviceId,
            UUID processDefinitionId,
            String processDefinitionName,
            String processDefinitionKey,
            Integer processDefinitionVersion,
            String processDefinitionStatus,
            Instant grantedAt,
            UUID grantedBy,
            String grantedByName) {
    }

    public record ServiceProcessParticipationResponse(
            UUID processDefinitionId,
            String processKey,
            String processName,
            String processStatus,
            UUID ownerTeamId,
            String ownerTeamName,
            int latestVersion,
            List<ServiceTopicParticipationResponse> topics) {
        public ServiceProcessParticipationResponse {
            topics = topics == null ? List.of() : List.copyOf(topics);
        }
    }

    public record ServiceTopicParticipationResponse(
            UUID permissionId,
            UUID topicId,
            String topicName,
            List<ServiceTaskReferenceResponse> serviceTasks,
            Instant grantedAt,
            UUID grantedBy,
            Long onlineWorkerCount) {
        public ServiceTopicParticipationResponse {
            serviceTasks = serviceTasks == null ? List.of() : List.copyOf(serviceTasks);
        }
    }

    public record ServiceTaskReferenceResponse(String elementId, String elementName) {
    }

    public record ServiceProcessReferenceResponse(
            UUID processDefinitionId,
            String processKey,
            String processName,
            String processStatus,
            UUID ownerTeamId,
            String ownerTeamName,
            int latestVersion,
            UUID topicId,
            String topicName,
            String elementId,
            String elementName) {
    }

    // ============================================================
    // RESPONSES — TOPIC PERMISSION
    // ============================================================

    public record ServiceTopicPermissionResponse(
            UUID id,
            UUID serviceId,
            UUID topicId,
            String topicName,
            Instant grantedAt,
            UUID grantedBy,
            Instant revokedAt,
            UUID revokedBy) {
    }

    public record OrphanServiceTopicPermissionResponse(
            UUID permissionId,
            UUID topicId,
            String topicName,
            Instant grantedAt,
            UUID grantedBy,
            Long onlineWorkerCount) {
    }

    public record BulkGrantTopicPermissionsResponse(
            List<UUID> granted, List<UUID> skipped, List<FailedGrant> failed) {

        public BulkGrantTopicPermissionsResponse {
            granted = granted == null ? List.of() : List.copyOf(granted);
            skipped = skipped == null ? List.of() : List.copyOf(skipped);
            failed = failed == null ? List.of() : List.copyOf(failed);
        }

        public record FailedGrant(UUID topicId, String reason) {
            public FailedGrant {
                Objects.requireNonNull(topicId, "topicId");
                reason = reason == null || reason.isBlank() ? "UNKNOWN" : reason.trim();
            }
        }
    }

    // ============================================================
    // RESPONSES — GROUPED VIEW
    // ============================================================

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

        public record ServiceTaskRef(String elementId, String elementName) {
        }

        public record PermissionEntry(
                UUID permissionId,
                Instant grantedAt,
                UUID grantedBy,
                Instant revokedAt,
                UUID revokedBy) {
        }

        public record OrphanGroup(
                UUID topicId, String topicName, PermissionEntry permission, Long workerCount) {
        }
    }
}