package com.workflowplatform.core.backgroundjob.service;

import com.workflowplatform.core.backgroundjob.dto.response.ClaimedBackgroundJobResponse;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface BackgroundJobLifecycleService {

  Optional<ClaimedBackgroundJobResponse> claimNext(BackgroundJobType type);

  void complete(UUID jobId, Map<String, Object> result, Integer processedCount);

  void fail(UUID jobId, String errorMessage);
}
