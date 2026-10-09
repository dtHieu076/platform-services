package com.workflowplatform.core.usertask.infrastructure.environment;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.usertask.application.port.out.UserTaskEnvironmentPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class SystemConfigUserTaskEnvironmentAdapter implements UserTaskEnvironmentPort {
  private final EnvironmentResolver resolver;

  @Override
  public UUID resolve(String environment) {
    return resolver.resolve(environment);
  }
}
