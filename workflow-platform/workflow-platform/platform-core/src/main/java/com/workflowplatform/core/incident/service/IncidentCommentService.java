package com.workflowplatform.core.incident.service;

import com.workflowplatform.core.incident.dto.response.IncidentCommentResponse;
import java.util.List;
import java.util.UUID;

public interface IncidentCommentService {

  List<IncidentCommentResponse> list(UUID environmentId, UUID incidentId);

  IncidentCommentResponse add(UUID environmentId, UUID incidentId, String content, UUID actorId);

  void delete(UUID environmentId, UUID incidentId, UUID commentId);
}
