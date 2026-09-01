package com.workflowplatform.core.systemconfig.interfaces.rest.mapper;

import com.workflowplatform.core.systemconfig.application.command.CreateEnvironmentCommand;
import com.workflowplatform.core.systemconfig.application.view.EnvironmentView;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.CreateEnvironmentRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.response.EnvironmentResponse;

public final class EnvironmentRestMapper {
    public CreateEnvironmentCommand toCommand(CreateEnvironmentRequest request) {
        return new CreateEnvironmentCommand(request.name(), request.displayName(), request.description(), Boolean.TRUE.equals(request.isProduction()));
    }

    public EnvironmentResponse toResponse(EnvironmentView view) {
        return new EnvironmentResponse(view.id(), view.name(), view.displayName(), view.description(), view.production(), view.createdAt(), view.updatedAt());
    }
}
