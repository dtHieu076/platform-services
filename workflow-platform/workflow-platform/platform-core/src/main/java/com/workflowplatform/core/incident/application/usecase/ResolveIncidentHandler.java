package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.ResolveIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.ResolveIncidentUseCase;
import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.view.ResolveIncidentView;
import com.workflowplatform.core.incident.domain.policy.IncidentResolvePolicy;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class ResolveIncidentHandler implements ResolveIncidentUseCase {

  private final IncidentRepositoryPort incidents;
  private final ZeebeIncidentCommandPort zeebe;
  private final IncidentAuditPort audit;
  private final IncidentResolvePolicy policy;
  private final ClockPort clock;

  public ResolveIncidentView execute(ResolveIncidentCommand input) {
    var incident =
        incidents.findByIdAndEnvironment(input.incidentId(), input.environmentId()).orElseThrow();
    policy.validate(incident.status().resolved(), input.resolutionNote());
    if (incident.zeebeIncidentKey() != null)
      zeebe.resolveIncident(incident.zeebeIncidentKey().value());
    var saved =
        incidents.save(incident.resolve(input.actorId(), input.resolutionNote(), clock.now()));
    audit.record("incident.resolve", saved.id().value(), input.resolutionNote(), input.actorId());
    return new ResolveIncidentView(
        saved.id().value(),
        saved.status().name().toLowerCase(),
        saved.resolvedAt(),
        saved.resolvedBy());
  }
}
