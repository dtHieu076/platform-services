package com.workflowplatform.core.processdefinition.infrastructure.integration;

import com.workflowplatform.core.processdefinition.application.port.out.ServiceCatalogPort;
import org.springframework.stereotype.Component;

@Component
public final class ServiceCatalogAdapter implements ServiceCatalogPort {
  public int countServicesForTopic(String topicName) {
    return 0;
  }

  public int countOnlineServicesForTopic(String topicName) {
    return 0;
  }
}
