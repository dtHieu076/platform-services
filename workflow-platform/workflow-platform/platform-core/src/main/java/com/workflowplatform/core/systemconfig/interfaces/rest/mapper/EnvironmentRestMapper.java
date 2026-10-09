package com.workflowplatform.core.systemconfig.interfaces.rest.mapper;

import com.workflowplatform.core.systemconfig.application.command.CreateEnvironmentCommand;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.CreateEnvironmentRequest;

public final class EnvironmentRestMapper {
  public CreateEnvironmentCommand toCommand(CreateEnvironmentRequest request) {
    return new CreateEnvironmentCommand(
        request.name(),
        request.displayName(),
        request.description(),
        Boolean.TRUE.equals(request.isProduction()));
  }
}
