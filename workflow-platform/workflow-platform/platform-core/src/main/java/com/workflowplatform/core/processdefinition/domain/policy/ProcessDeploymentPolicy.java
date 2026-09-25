package com.workflowplatform.core.processdefinition.domain.policy;

import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import com.workflowplatform.core.processdefinition.application.command.TopicServiceAssignment;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Kiểm soát các quy tắc triển khai quy trình và chống xung đột định danh
 */
public final class ProcessDeploymentPolicy {

    /* Chặn triển khai nếu phát sinh lỗi cú pháp, thiếu topic hoặc sai FEEL */
    public void validateParseResult(boolean valid, List<String> errors) {
        if (!valid && errors != null && !errors.isEmpty()) {
            throw BusinessException.of(
                    ErrorCode.BPMN_VALIDATION_FAILED,
                    "BPMN validation failed: " + String.join("; ", errors)
            );
        }
    }

    /* Chống ghi đề trùng  xuyên team */
    public void validateCrossTeamConflict(UUID existingOwnerTeamId, UUID requestedOwnerTeamId) {
        if (existingOwnerTeamId != null && !Objects.equals(existingOwnerTeamId, requestedOwnerTeamId)) {
            throw BusinessException.of(
                    ErrorCode.PROCESS_KEY_OWNER_CONFLICT,
                    "Process definition already exists and is managed by another team."
            );
        }
    }

    public void validateTopicAssignments(
        List<String> referencedTopics,
        List<TopicServiceAssignment> assignments
) {
    List<String> safeReferencedTopics = referencedTopics == null ? List.of() : referencedTopics;
    List<TopicServiceAssignment> safeAssignments = assignments == null ? List.of() : assignments;

    Set<String> expectedTopics = new HashSet<>();
    for (String topic : safeReferencedTopics) {
        if (topic == null || topic.isBlank()) {
            continue;
        }
        expectedTopics.add(topic.trim());
    }

    Set<String> assignedTopics = new HashSet<>();
    for (TopicServiceAssignment assignment : safeAssignments) {
        if (assignment == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Topic assignment must not be null");
        }

        String topicName = assignment.topicName();
        if (topicName == null || topicName.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Topic assignment topicName is required");
        }

        Objects.requireNonNull(assignment.primaryServiceId(), "primaryServiceId is required");

        String normalizedTopicName = topicName.trim();
        if (!assignedTopics.add(normalizedTopicName)) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Duplicate Topic assignment: " + normalizedTopicName
            );
        }
    }

    if (!assignedTopics.equals(expectedTopics)) {
        Set<String> missingTopics = new HashSet<>(expectedTopics);
        missingTopics.removeAll(assignedTopics);

        Set<String> unexpectedTopics = new HashSet<>(assignedTopics);
        unexpectedTopics.removeAll(expectedTopics);

        throw BusinessException.of(
                ErrorCode.VALIDATION_ERROR,
                "Topic assignments do not match BPMN Topics. "
                        + "Missing=" + missingTopics
                        + ", unexpected=" + unexpectedTopics
        );
    }
}
}
