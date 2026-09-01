package com.workflowplatform.core.worker.interfaces.rest.mapper;

import com.workflowplatform.core.worker.application.query.ListWorkersQuery;
import com.workflowplatform.core.worker.application.view.WorkerView;
import com.workflowplatform.core.worker.interfaces.rest.request.ListWorkersRequest;
import com.workflowplatform.core.worker.interfaces.rest.response.WorkerResponse;

public final class WorkerRestMapper {
    public ListWorkersQuery toQuery(ListWorkersRequest request) {
        return new ListWorkersQuery(request.environment(), request.serviceId(), request.topic());
    }

    public WorkerResponse toResponse(WorkerView view) {
        return new WorkerResponse(
            view.workerId(),
            view.serviceId(),
            view.serviceName(),
            view.grantedTopics(),
            view.maxJobs(),
            view.jobTimeoutMs(),
            view.registeredAt(),
            view.metadata(),
            view.lastHeartbeat());
    }
}
