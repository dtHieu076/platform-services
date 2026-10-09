package com.workflowplatform.core.worker.interfaces.rest.mapper;

import com.workflowplatform.core.worker.application.query.ListWorkersQuery;
import com.workflowplatform.core.worker.interfaces.rest.request.ListWorkersRequest;

public final class WorkerRestMapper {
  public ListWorkersQuery toQuery(ListWorkersRequest request) {
    return new ListWorkersQuery(request.environment(), request.serviceId(), request.topic());
  }
}
