package com.workflowplatform.core.worker.policy;

import com.workflowplatform.core.worker.entity.Worker;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class WorkerFilterPolicy {

  public boolean matchesEnvironment(Worker worker, UUID environmentId) {
    return environmentId == null || environmentId.equals(worker.environmentId());
  }

  public boolean matchesService(Worker worker, UUID serviceId) {
    return serviceId == null || serviceId.equals(worker.serviceId());
  }

  public boolean matchesTopic(Worker worker, String topic) {
    return worker.hasTopic(topic);
  }
}
