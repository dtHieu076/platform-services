package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.RetryIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.RetryIncidentUseCase;
import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.view.RetryIncidentView;
import com.workflowplatform.core.incident.domain.policy.IncidentRetryPolicy;
import java.time.Clock;

public final class RetryIncidentHandler implements RetryIncidentUseCase {
 private final IncidentRepositoryPort incidents; private final JobRetryPort jobs; private final IncidentAuditPort audit; private final IncidentRetryPolicy policy; private final Clock clock;
 public RetryIncidentHandler(IncidentRepositoryPort incidents, JobRetryPort jobs, IncidentAuditPort audit, IncidentRetryPolicy policy, Clock clock){this.incidents=incidents;this.jobs=jobs;this.audit=audit;this.policy=policy;this.clock=clock;}
 public RetryIncidentView execute(RetryIncidentCommand input){var incident=incidents.findByIdAndEnvironment(input.incidentId(),input.environmentId()).orElseThrow(); policy.validate(incident.status().resolved()); if(incident.jobId()!=null) jobs.retryJob(incident.jobId().value(), input.note()); var saved=incidents.save(incident.retry(clock.instant())); audit.record("incident.retry", saved.id().value(), input.note(), input.actorId()); return new RetryIncidentView(saved.id().value(), saved.retryAttempts().value(), saved.lastRetryAt());}
}
