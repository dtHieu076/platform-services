package com.workflowplatform.core.worker.domain.policy;

import com.workflowplatform.core.worker.domain.model.Worker;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public final class WorkerFilterPolicy {
  public boolean matchesEnvironment(Worker worker, UUID environmentId) {
    return environmentId == null || environmentId.equals(worker.environmentId().value());
  }

  public boolean matchesService(Worker worker, UUID serviceId) {
    return serviceId == null || serviceId.equals(worker.serviceId().value());
  }

  public boolean matchesTopic(Worker worker, String topic) {
    return topic == null || topic.isBlank() || worker.grantedTopics().contains(topic);
  }
}
