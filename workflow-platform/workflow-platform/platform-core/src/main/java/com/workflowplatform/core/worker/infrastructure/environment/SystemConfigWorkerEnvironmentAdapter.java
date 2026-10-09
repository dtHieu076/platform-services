package com.workflowplatform.core.worker.infrastructure.environment;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.worker.application.port.out.WorkerEnvironmentPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class SystemConfigWorkerEnvironmentAdapter implements WorkerEnvironmentPort {
  private final EnvironmentResolver resolver;

  @Override
  public UUID resolve(String environment) {
    return resolver.resolve(environment);
  }
}
