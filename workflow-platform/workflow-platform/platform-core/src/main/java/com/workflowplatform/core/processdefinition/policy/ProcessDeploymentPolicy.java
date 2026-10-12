package com.workflowplatform.core.processdefinition.policy;

import com.workflowplatform.core.processdefinition.dto.request.DeployProcessDefinitionRequest;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class ProcessDeploymentPolicy {

  private static final String BPMN_VALIDATION_FAILED_PREFIX = "BPMN validation failed: ";
  private static final String TOPIC_MISMATCH_PREFIX = "Topic assignments do not match BPMN Topics.";

  /** Chặn deploy nếu validator phát hiện lỗi cú pháp, thiếu topic, hoặc FEEL sai. */
  public void validateParseResult(boolean valid, List<String> errors) {
    if (!valid && errors != null && !errors.isEmpty()) {
      throw BusinessException.of(
          ErrorCode.BPMN_VALIDATION_FAILED,
          BPMN_VALIDATION_FAILED_PREFIX + String.join("; ", errors));
    }
  }

  /** Chống ghi đè xuyên team — process definition đã tồn tại và thuộc team khác. */
  public void validateCrossTeamConflict(UUID existingOwnerTeamId, UUID requestedOwnerTeamId) {
    if (existingOwnerTeamId != null && !Objects.equals(existingOwnerTeamId, requestedOwnerTeamId)) {
      throw BusinessException.of(
          ErrorCode.PROCESS_KEY_OWNER_CONFLICT,
          "Process definition already exists and is managed by another team.");
    }
  }

  /** Assignment phải khớp chính xác tập Topic được parse từ BPMN. */
  public void validateTopicAssignments(
      List<String> referencedTopics,
      List<DeployProcessDefinitionRequest.TopicServiceAssignment> assignments) {

    List<String> safeReferencedTopics = referencedTopics == null ? List.of() : referencedTopics;
    List<DeployProcessDefinitionRequest.TopicServiceAssignment> safeAssignments =
        assignments == null ? List.of() : assignments;

    Set<String> expectedTopics = new HashSet<>();
    for (String topic : safeReferencedTopics) {
      if (topic == null || topic.isBlank()) {
        continue;
      }
      expectedTopics.add(topic.trim());
    }

    Set<String> assignedTopics = new HashSet<>();
    for (var assignment : safeAssignments) {
      if (assignment == null) {
        throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Topic assignment must not be null");
      }

      String topicName = assignment.topicName();
      if (topicName == null || topicName.isBlank()) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "Topic assignment topicName is required");
      }

      Objects.requireNonNull(assignment.primaryServiceId(), "primaryServiceId is required");

      String normalizedTopicName = topicName.trim();
      if (!assignedTopics.add(normalizedTopicName)) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "Duplicate Topic assignment: " + normalizedTopicName);
      }
    }

    if (!assignedTopics.equals(expectedTopics)) {
      Set<String> missingTopics = new HashSet<>(expectedTopics);
      missingTopics.removeAll(assignedTopics);

      Set<String> unexpectedTopics = new HashSet<>(assignedTopics);
      unexpectedTopics.removeAll(expectedTopics);

      throw BusinessException.of(
          ErrorCode.VALIDATION_ERROR,
          TOPIC_MISMATCH_PREFIX + " Missing=" + missingTopics + ", unexpected=" + unexpectedTopics);
    }
  }
}
