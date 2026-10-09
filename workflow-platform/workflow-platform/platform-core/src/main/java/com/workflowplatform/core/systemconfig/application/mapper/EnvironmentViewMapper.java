package com.workflowplatform.core.systemconfig.application.mapper;

import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import com.workflowplatform.core.systemconfig.domain.model.Environment;
import org.springframework.stereotype.Component;

@Component
public final class EnvironmentViewMapper {
  public EnvironmentView toView(Environment environment) {
    return new EnvironmentView(
        environment.id(),
        environment.name(),
        environment.displayName(),
        environment.description(),
        environment.production(),
        environment.createdAt(),
        environment.updatedAt());
  }
}
