package com.workflowplatform.core.topic.infrastructure.environment;

import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.topic.application.port.out.TopicEnvironmentPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class SystemConfigTopicEnvironmentAdapter implements TopicEnvironmentPort {
  private final EnvironmentResolver resolver;

  @Override
  public UUID resolve(String environment) {
    return resolver.resolve(environment);
  }
}
