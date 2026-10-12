package com.workflowplatform.core.backgroundjob.service;

import com.workflowplatform.core.backgroundjob.dto.request.ListBackgroundJobsRequest;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobDetailsResponse;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobPageResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;

public interface BackgroundJobQueryService {

  BackgroundJobDetailsResponse getById(UUID jobId);

  BackgroundJobPageResponse list(ListBackgroundJobsRequest request);

  void writeLogCsv(UUID jobId, OutputStream out) throws IOException;
}
