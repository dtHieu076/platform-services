package com.workflowplatform.core.worker.service;

import com.workflowplatform.core.worker.dto.request.ListWorkersRequest;
import com.workflowplatform.core.worker.dto.response.ActiveWorkerResponse;
import com.workflowplatform.core.worker.dto.response.WorkerResponse;
import java.util.List;
import java.util.Optional;

public interface WorkerQueryService {

  List<WorkerResponse> list(ListWorkersRequest request);

  Optional<ActiveWorkerResponse> findActiveById(String workerId);
}
