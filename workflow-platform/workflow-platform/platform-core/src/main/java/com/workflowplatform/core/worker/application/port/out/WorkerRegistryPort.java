package com.workflowplatform.core.worker.application.port.out;

import com.workflowplatform.core.worker.domain.model.Worker;
import com.workflowplatform.core.worker.domain.valueobject.EnvironmentId;
import com.workflowplatform.core.worker.domain.valueobject.LastHeartbeat;
import com.workflowplatform.core.worker.domain.valueobject.ServiceId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerId;
import com.workflowplatform.core.worker.domain.valueobject.WorkerMetadata;
import java.util.List;
import java.util.Optional;

public interface WorkerRegistryPort {
    Worker register(Worker worker);

    Optional<Worker> findActiveById(WorkerId workerId);

    Optional<Worker> refreshHeartbeat(
            WorkerId workerId,
            ServiceId serviceId,
            EnvironmentId environmentId,
            LastHeartbeat heartbeat,
            WorkerMetadata metadata);

    List<Worker> findActiveWorkers();
}
