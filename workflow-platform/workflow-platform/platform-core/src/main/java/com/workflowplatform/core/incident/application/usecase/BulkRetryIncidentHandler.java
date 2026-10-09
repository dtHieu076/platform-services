package com.workflowplatform.core.incident.application.usecase;

import com.workflowplatform.core.incident.application.command.BulkRetryIncidentCommand;
import com.workflowplatform.core.incident.application.port.in.BulkRetryIncidentUseCase;
import com.workflowplatform.core.incident.application.port.out.*;
import com.workflowplatform.core.incident.application.query.ListIncidentsQuery;
import com.workflowplatform.core.incident.application.view.BulkRetryIncidentView;
import com.workflowplatform.core.incident.domain.policy.IncidentBulkRetryPolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public final class BulkRetryIncidentHandler implements BulkRetryIncidentUseCase {

  private final IncidentQueryPort query;
  private final BackgroundJobPort jobs;
  private final IncidentBulkRetryPolicy policy;

  public BulkRetryIncidentView execute(BulkRetryIncidentCommand input) {
    var q =
        new ListIncidentsQuery(
            input.environmentId(),
            1,
            1,
            input.status(),
            input.processDefinitionId(),
            input.topicId(),
            input.incidentType(),
            input.createdAfter(),
            input.createdBefore(),
            "createdAt",
            "desc");
    int matched = query.countMatching(q);
    policy.validate(matched, input.note());
    if (policy.asyncRequired(matched)) {
      var jobId = jobs.enqueueBulkRetry(input.environmentId(), input.note());
      return new BulkRetryIncidentView("async", matched, null, jobId);
    }
    return new BulkRetryIncidentView("sync", matched, 0, null);
  }
}
