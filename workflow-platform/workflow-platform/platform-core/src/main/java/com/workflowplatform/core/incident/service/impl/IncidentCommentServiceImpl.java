package com.workflowplatform.core.incident.service.impl;

import com.workflowplatform.core.incident.dto.response.IncidentCommentResponse;
import com.workflowplatform.core.incident.entity.IncidentCommentEntity;
import com.workflowplatform.core.incident.integration.IdentityLookupPort;
import com.workflowplatform.core.incident.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.incident.mapper.IncidentMapper;
import com.workflowplatform.core.incident.repository.IncidentCommentRepository;
import com.workflowplatform.core.incident.repository.IncidentRepository;
import com.workflowplatform.core.incident.service.IncidentCommentService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class IncidentCommentServiceImpl implements IncidentCommentService {

  private final IncidentCommentRepository comments;
  private final IncidentRepository incidents;
  private final IdentityLookupPort identities;
  private final ProcessInstanceLookupPort processInstances;

  // ============================================================
  // 1. LIST
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public List<IncidentCommentResponse> list(UUID environmentId, UUID incidentId) {
    requireIncidentExists(environmentId, incidentId);

    return comments.findByIncidentIdOrderByCreatedAtAsc(incidentId).stream()
        .map(this::toView)
        .toList();
  }

  // ============================================================
  // 2. ADD
  // ============================================================

  @Override
  public IncidentCommentResponse add(
      UUID environmentId, UUID incidentId, String content, UUID actorId) {
    requireIncidentExists(environmentId, incidentId);

    // Entity validate content (non-blank, ≤ 2000)
    IncidentCommentEntity saved =
        comments.save(IncidentCommentEntity.create(incidentId, content, actorId));

    return toView(saved);
  }

  // ============================================================
  // 3. DELETE
  // ============================================================

  @Override
  public void delete(UUID environmentId, UUID incidentId, UUID commentId) {
    requireIncidentExists(environmentId, incidentId);
    comments.deleteById(commentId);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private void requireIncidentExists(UUID environmentId, UUID incidentId) {
    Objects.requireNonNull(environmentId, "environmentId is required");
    Objects.requireNonNull(incidentId, "incidentId is required");

    boolean exists =
        incidents
            .findById(incidentId)
            .filter(
                e -> processInstances.belongsToEnvironment(e.getProcessInstanceId(), environmentId))
            .isPresent();

    if (!exists) {
      throw BusinessException.of(ErrorCode.INCIDENT_NOT_FOUND, "Incident not found");
    }
  }

  private IncidentCommentResponse toView(IncidentCommentEntity entity) {
    String createdByName = identities.displayName(entity.getCreatedBy());
    return IncidentMapper.toComment(entity, createdByName);
  }
}
