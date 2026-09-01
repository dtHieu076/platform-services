package com.workflowplatform.core.incident.application.port.out;

import com.workflowplatform.core.incident.domain.model.IncidentComment;
import java.util.*;

public interface IncidentCommentRepositoryPort {
    IncidentComment save(IncidentComment comment);
    void delete(UUID commentId);
    java.util.List<IncidentComment> findByIncidentId(UUID incidentId);
}
