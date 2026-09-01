package com.workflowplatform.core.integration.application.mapper;

import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.application.view.ServiceView;
import com.workflowplatform.core.integration.domain.model.Service;
import java.util.List;

public final class ServiceViewMapper {

    public ServiceView toView(Service service) {
        if (service == null) {
            return null;
        }
        return new ServiceView(
                service.id().value(),
                service.environmentId(),
                service.name().value(),
                service.displayName().value(),
                service.description() == null ? null : service.description().value(),
                service.ownerTeamId(),
                service.status().dbValue(),
                service.communicationMode().dbValue(),
                service.kafkaCommandTopic() == null ? null : service.kafkaCommandTopic().value(),
                service.kafkaResultTopic() == null ? null : service.kafkaResultTopic().value(),
                service.maxConcurrentTasks() == null ? null : service.maxConcurrentTasks().value(),
                service.maxTasksPerSecond() == null ? null : service.maxTasksPerSecond().value(),
                service.lastHeartbeatAt(),
                service.connectionStatus().dbValue(),
                service.createdAt(),
                service.updatedAt()
        );
    }

    public ServiceDetailView toDetail(Service service) {
        return new ServiceDetailView(toView(service), List.of(), List.of(), List.of(), List.of());
    }
}
