package com.workflowplatform.core.worker.service;

import com.workflowplatform.core.worker.dto.request.RefreshWorkerHeartbeatRequest;
import com.workflowplatform.core.worker.dto.request.RegisterWorkerRequest;
import com.workflowplatform.core.worker.dto.response.ActiveWorkerResponse;
import com.workflowplatform.core.worker.dto.response.WorkerHeartbeatResponse;
import java.time.Instant;

public interface WorkerCommandService {

  ActiveWorkerResponse register(RegisterWorkerRequest request);

  WorkerHeartbeatResponse refreshHeartbeat(RefreshWorkerHeartbeatRequest request);

  void unregister(String workerId);

  void markDisconnected(String workerId, Instant at);
}
