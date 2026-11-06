package com.workflowplatform.sdk.worker.context;

import com.workflowplatform.sdk.api.model.JobKey;
import java.time.Instant;
import java.util.List;

public interface JobLogBuffer {

  void record(JobKey jobKey, JobLogEntry entry);

  List<JobLogEntry> snapshot(JobKey jobKey, Instant from, Instant to, int maxLines);

  List<JobLogEntry> recent(JobKey jobKey, int maxLines);

  void evict(JobKey jobKey);

  void evictAll();

  int size();
}
