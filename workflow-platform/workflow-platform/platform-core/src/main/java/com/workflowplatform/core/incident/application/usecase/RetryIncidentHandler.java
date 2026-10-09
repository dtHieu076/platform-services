package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.RetryIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.RetryIncidentUseCase;
import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.view.RetryIncidentView;
import com.workflowplatform.core.incident.domain.policy.IncidentRetryPolicy;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class RetryIncidentHandler implements RetryIncidentUseCase {

  private final IncidentRepositoryPort incidents;
  private final JobRetryPort jobs;
  private final IncidentAuditPort audit;
  private final IncidentRetryPolicy policy;
  private final ClockPort clock;

  public RetryIncidentView execute(RetryIncidentCommand input) {
    var incident =
        incidents.findByIdAndEnvironment(input.incidentId(), input.environmentId()).orElseThrow();
    policy.validate(incident.status().resolved());
    if (incident.jobId() != null) jobs.retryJob(incident.jobId().value(), input.note());
    var saved = incidents.save(incident.retry(clock.now()));
    audit.record("incident.retry", saved.id().value(), input.note(), input.actorId());
    return new RetryIncidentView(
        saved.id().value(), saved.retryAttempts().value(), saved.lastRetryAt());
  }
}
