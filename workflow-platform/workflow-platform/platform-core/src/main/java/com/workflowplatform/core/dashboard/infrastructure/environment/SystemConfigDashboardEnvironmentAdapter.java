package com.workflowplatform.core.dashboard.infrastructure.environment;

import com.workflowplatform.core.dashboard.application.port.out.DashboardEnvironmentPort;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class SystemConfigDashboardEnvironmentAdapter implements DashboardEnvironmentPort {

  private final EnvironmentResolver resolver;

  @Override
  public UUID resolve(String environment) {
    return resolver.resolve(environment);
  }
}
