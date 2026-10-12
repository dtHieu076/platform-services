package com.workflowplatform.core.integration.integration;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Cross-module read port cho service detail: đọc job data từ module job. */
public interface ServiceJobLookupPort {

  long countInFlightJobs(UUID serviceId);

  long countFailedJobsSince(UUID serviceId, Instant since);

  List<RecentFailureItem> findRecentFailures(UUID serviceId, Instant since, int limit);

  record RecentFailureItem(
      UUID jobId,
      Long zeebeJobKey,
      String topicName,
      UUID processInstanceId,
      String elementId,
      String elementName,
      String errorMessage,
      Instant completedAt) {}
}
