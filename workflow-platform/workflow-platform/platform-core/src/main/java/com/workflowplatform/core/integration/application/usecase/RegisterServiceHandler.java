package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.command.RegisterServiceCommand;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.RegisterServiceUseCase;
import com.workflowplatform.core.integration.application.port.out.EnvironmentResolverPort;
import com.workflowplatform.core.integration.application.port.out.IntegrationAuditPort;
import com.workflowplatform.core.integration.application.port.out.ServiceRepositoryPort;
import com.workflowplatform.core.integration.application.port.out.TeamLookupPort;
import com.workflowplatform.core.integration.application.view.ServiceDetailView;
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

    public RegisterServiceHandler(
            ServiceRepositoryPort services,
            EnvironmentResolverPort environments,
            TeamLookupPort teams,
            ServiceRegistrationPolicy policy,
            IntegrationAuditPort audit,
            ServiceViewMapper mapper,
            ClockPort clock) {
        this.services = Objects.requireNonNull(services, "services");
        this.environments = Objects.requireNonNull(environments, "environments");
        this.teams = Objects.requireNonNull(teams, "teams");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public ServiceDetailView execute(RegisterServiceCommand command) {
        Objects.requireNonNull(command, "command");
        Instant now = clock.now();

        // 1. Phân giải Environment UUID
        UUID environmentId = environments.resolve(command.environment());

        // 2. Thẩm định Domain Policies
        boolean nameExists = services.existsByEnvironmentAndName(environmentId, command.name().trim().toLowerCase());
        policy.validateUniqueName(nameExists, command.name());

        boolean ownerExists = command.ownerTeamId() != null && teams.exists(command.ownerTeamId());
        policy.validateOwnerTeam(command.ownerTeamId(), ownerExists);

        CommunicationMode commMode = CommunicationMode.from(command.communicationMode());
        policy.validateTransport(commMode, command.kafkaCommandTopic(), command.kafkaResultTopic());

        // 3. Khởi tạo Aggregate Root Service với status INACTIVE
        Service newService = Service.register(
                environmentId,
                command.name(),
                command.displayName(),
                command.description(),
                command.ownerTeamId(),
                command.communicationMode(),
                command.kafkaCommandTopic(),
                command.kafkaResultTopic(),
                command.maxConcurrentTasks(),
                command.maxTasksPerSecond(),
                command.actorId(),
                now
        );

        // 4. Lưu bền vững vào CSDL
        Service saved = services.save(newService);

        // 5. Ghi nhận Nhật ký kiểm toán Bất biến qua Outbound Port (BR-004 / BR-005)
        Map<String, Object> details = new HashMap<>();
        details.put("serviceId", saved.id().value().toString());
        details.put("name", saved.name().value());
        details.put("displayName", saved.displayName().value());
        details.put("ownerTeamId", saved.ownerTeamId() != null ? saved.ownerTeamId().toString() : null);
        details.put("status", saved.status().dbValue());
        details.put("communicationMode", saved.communicationMode().dbValue());
        if (saved.communicationMode() == CommunicationMode.KAFKA) {
            details.put("kafkaCommandTopic", saved.kafkaCommandTopic() != null ? saved.kafkaCommandTopic().value() : null);
            details.put("kafkaResultTopic", saved.kafkaResultTopic() != null ? saved.kafkaResultTopic().value() : null);
        }
        details.put("maxConcurrentTasks", saved.maxConcurrentTasks() != null ? saved.maxConcurrentTasks().value() : null);
        details.put("maxTasksPerSecond", saved.maxTasksPerSecond() != null ? saved.maxTasksPerSecond().value() : null);

        audit.serviceRegistered(
                command.actorId(),
                saved.id().value(),
                saved.name().value(),
                saved.displayName().value(),
                details,
                command.ipAddress(),
                command.userAgent()
        );

        // 6. Trả về Application View Model
        return mapper.toDetail(saved);
    }
}
