package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.RegisterServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.IntegrationAuditPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.application.view.ServiceView;
import com.workflowplatform.core.integration.domain.model.Service;
import com.workflowplatform.core.integration.domain.policy.ServiceRegistrationPolicy;
import com.workflowplatform.core.integration.domain.valueobject.CommunicationMode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Use Case Handler điều phối toàn bộ nghiệp vụ đăng ký Service vệ tinh mới (UC-SM-01 / US-033).
 */
public final class RegisterServiceHandler implements RegisterServiceUseCase {

    private final ServiceRepositoryPort services;
    private final EnvironmentResolverPort environments;
    private final TeamLookupPort teams;
    private final ServiceRegistrationPolicy policy;
    private final IntegrationAuditPort audit;
    private final ServiceViewMapper mapper;
    private final ClockPort clock;

    public RegisterServiceHandler(ServiceRepositoryPort services, EnvironmentResolverPort environments, TeamLookupPort teams,
            ServiceRegistrationPolicy policy, IntegrationAuditPort audit, ServiceViewMapper mapper, ClockPort clock) {
        this.services = Objects.requireNonNull(services, "services");
        this.environments = Objects.requireNonNull(environments, "environments");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public ServiceView execute(RegisterServiceCommand command) {
        Objects.requireNonNull(command, "command");

        Instant now = clock.now();
        UUID environmentId = environments.resolve(command.environment());

        boolean serviceIdExists = services.existsByEnvironmentAndName(environmentId, command.serviceId());

        policy.validateUniqueServiceId(serviceIdExists, command.serviceId());

        boolean ownerTeamExists = teams.exists(command.ownerTeamId());

        policy.validateOwnerTeam(command.ownerTeamId(), ownerTeamExists);

        CommunicationMode communicationMode = CommunicationMode.from(command.communicationMode());

        policy.validateTransport(communicationMode, command.kafkaCommandTopic(), command.kafkaResultTopic());

        Service newService = Service.register(environmentId, command.serviceId(), command.displayName(), command.description(),
                command.ownerTeamId(), command.communicationMode(), command.kafkaCommandTopic(), command.kafkaResultTopic(),
                command.maxConcurrentTasks(), command.maxTasksPerSecond(), command.actorId(), now);

        Service saved = services.save(newService);

        Map<String, Object> details = new HashMap<>();
        details.put("id", saved.id().value().toString());
        details.put("serviceId", saved.name().value());
        details.put("displayName", saved.displayName().value());
        details.put("ownerTeamId", saved.ownerTeamId().toString());
        details.put("lifecycleStatus", saved.status().dbValue());
        details.put("connectionStatus", saved.connectionStatus().dbValue());
        details.put("communicationMode", saved.communicationMode().dbValue());
        details.put("maxConcurrentTasks", saved.maxConcurrentTasks().value());
        details.put("maxTasksPerSecond", saved.maxTasksPerSecond().value());

        if (saved.communicationMode() == CommunicationMode.KAFKA) {
            details.put("kafkaCommandTopic", saved.kafkaCommandTopic().value());
            details.put("kafkaResultTopic", saved.kafkaResultTopic().value());
        }

        audit.serviceRegistered(command.actorId(), saved.id().value(), saved.name().value(), saved.displayName().value(), details,
                command.ipAddress(), command.userAgent());

        return mapper.toView(saved);
    }
}
