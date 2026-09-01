package com.workflowplatform.core.incident.application.port.out;

import com.workflowplatform.core.incident.domain.model.Incident;
import java.util.*;

public interface IncidentRepositoryPort {
    Optional<Incident> findById(UUID incidentId);
    Optional<Incident> findByIdAndEnvironment(UUID incidentId, UUID environmentId);
    Incident save(Incident incident);
}
