package com.workflowplatform.core.processinstance.service;

import com.workflowplatform.core.processinstance.dto.request.AppendTimelineEventRequest;
import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceTimelineRequest;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceTimelineResponse;
import java.util.UUID;

public interface ProcessInstanceTimelineService {

  /**
   * Append 1 timeline event. Idempotent theo (processInstanceId, zeebePosition). Trả về UUID của
   * event mới, hoặc null nếu event đã tồn tại (replay).
   *
   * <p>Được gọi từ cross-module (job, incident, usertask) — không nhận actor context vì actor đã
   * nằm trong request.
   */
  UUID append(AppendTimelineEventRequest request);

  /** Query timeline với filter (from, to, eventTypes, pagination). */
  ProcessInstanceTimelineResponse query(
      UUID environmentId, UUID instanceId, GetProcessInstanceTimelineRequest request);
}
