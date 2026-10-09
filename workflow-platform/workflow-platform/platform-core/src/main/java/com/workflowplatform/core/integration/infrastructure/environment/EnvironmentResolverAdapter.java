package com.workflowplatform.core.integration.infrastructure.environment;

import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class EnvironmentResolverAdapter implements EnvironmentResolverPort {
  private final EnvironmentResolver delegate;

  public UUID resolve(String environment) {
    return delegate.resolve(environment);
  }
}
