package com.workflowplatform.core.backgroundjob.service;

import com.workflowplatform.core.backgroundjob.dto.request.AppendBackgroundJobItemRequest;
import com.workflowplatform.core.backgroundjob.dto.request.CreateBackgroundJobRequest;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobItemResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobReceiptResponse;
import java.util.UUID;

public interface BackgroundJobCommandService {

  BackgroundJobReceiptResponse create(CreateBackgroundJobRequest request, UUID actorId);

  void cancel(UUID jobId, String reason, String actorEmail);

  BackgroundJobItemResponse appendItem(AppendBackgroundJobItemRequest request);
}
