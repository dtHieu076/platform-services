package com.workflowplatform.core.integration.interfaces.rest.mapper;

import com.workflowplatform.core.integration.application.command.GenerateServiceCredentialCommand;
import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.command.UpdateServiceCommand;
import com.workflowplatform.core.integration.application.view.CredentialCreatedView;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
import com.workflowplatform.core.integration.application.view.ServicePageView;
import com.workflowplatform.core.integration.application.view.ServiceView;
import com.workflowplatform.core.integration.interfaces.rest.request.GenerateServiceCredentialRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.interfaces.rest.response.CredentialCreatedResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServicePageResponse;
import com.workflowplatform.core.integration.interfaces.rest.response.ServiceResponse;
import java.util.List;
import java.util.UUID;

public final class ServiceRestMapper {

    public RegisterServiceCommand toCommand(
            String environment,
            RegisterServiceRequest request,
            UUID actorId,
            String ipAddress,
            String userAgent) {
        return new RegisterServiceCommand(
                environment,
                request.name(),
                request.displayName(),
                request.description(),
                request.ownerTeamId(),
                request.communicationMode(),
                request.kafkaCommandTopic(),
                request.kafkaResultTopic(),
                request.maxConcurrentTasks(),
                request.maxTasksPerSecond(),
                actorId,
                ipAddress,
                userAgent
        );
    }

    public UpdateServiceCommand toCommand(String environment, UUID serviceId, UpdateServiceRequest request, UUID actorId) {
        return new UpdateServiceCommand(
                environment,
                serviceId,
                request.displayName(),
                request.description(),
                request.ownerTeamId(),
                request.maxConcurrentTasks(),
                request.maxTasksPerSecond(),
                actorId);
    }

    public GenerateServiceCredentialCommand toCommand(String environment, UUID serviceId, GenerateServiceCredentialRequest request, UUID actorId) {
        return new GenerateServiceCredentialCommand(
                environment,
                serviceId,
                request.label(),
                request.expiresAt(),
                Boolean.TRUE.equals(request.revokeExisting()),
                actorId);
    }

    public ServiceResponse toResponse(ServiceView view) {
        if (view == null) {
            return null;
        }
        return new ServiceResponse(
                view.id(), view.environmentId(), view.name(), view.displayName(), view.description(), view.ownerTeamId(),
                view.status(), view.communicationMode(), view.kafkaCommandTopic(), view.kafkaResultTopic(),
                view.maxConcurrentTasks(), view.maxTasksPerSecond(),
                view.lastHeartbeatAt(), view.connectionStatus(), view.createdAt(), view.updatedAt());
    }

    public ServiceDetailResponse toResponse(ServiceDetailView view) {
        if (view == null) {
            return null;
        }
        return new ServiceDetailResponse(toResponse(view.service()), List.of(), List.of(), List.of(), List.of());
    }

    public ServicePageResponse toResponse(ServicePageView view) {
        return new ServicePageResponse(view.items().stream().map(this::toResponse).toList(), view.totalItems(), view.page(), view.pageSize());
    }

    public CredentialCreatedResponse toResponse(CredentialCreatedView view) {
        return new CredentialCreatedResponse(view.credentialId(), view.serviceId(), view.apiKey(), view.apiKeyPrefix(), view.expiresAt());
    }
}
