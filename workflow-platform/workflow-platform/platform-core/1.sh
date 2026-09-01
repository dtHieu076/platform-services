#!/usr/bin/env bash
set -euo pipefail

echo "================================================================================"
echo "==> ĐỒNG BỘ MÔ HÌNH AUDIT CỦA MODULE INTEGRATION THEO CHUẨN IDENTITYACCESS..."
echo "================================================================================"

# -----------------------------------------------------------------------------
# 1. TẦNG AUDITLOG: GIỮ NGUYÊN INTERFACE THUẦN KHIẾT AuditLogWriter
# -----------------------------------------------------------------------------
mkdir -p src/main/java/com/workflowplatform/core/auditlog/application/port/in
cat << 'EOF' > src/main/java/com/workflowplatform/core/auditlog/application/port/in/AuditLogWriter.java
package com.workflowplatform.core.auditlog.application.port.in;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;

/**
 * Inbound Port trung tâm nhận yêu cầu ghi nhận nhật ký kiểm toán từ tất cả các Module trong hệ thống.
 */
public interface AuditLogWriter {
    void write(AppendAuditLogCommand command);
}
EOF

# -----------------------------------------------------------------------------
# 2. TẦNG INTEGRATION - OUTBOUND PORT: IntegrationAuditPort (Chuẩn Domain Methods)
# -----------------------------------------------------------------------------
mkdir -p src/main/java/com/workflowplatform/core/integration/application/port/out
cat << 'EOF' > src/main/java/com/workflowplatform/core/integration/application/port/out/IntegrationAuditPort.java
package com.workflowplatform.core.integration.application.port.out;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Outbound Port ghi nhận nhật ký kiểm toán cho Module Integration (tương tự TeamAuditPort / UserAuditPort).
 */
public interface IntegrationAuditPort {

    void serviceRegistered(
            UUID actorId,
            UUID serviceId,
            String name,
            String displayName,
            Map<String, Object> details,
            String ipAddress,
            String userAgent
    );

    void serviceUpdated(
            UUID actorId,
            UUID serviceId,
            String displayName,
            Map<String, Object> beforeState,
            Map<String, Object> afterState,
            String ipAddress,
            String userAgent
    );

    void serviceActivated(UUID actorId, UUID serviceId, String displayName, String reason);

    void serviceDeactivated(UUID actorId, UUID serviceId, String displayName, String reason);

    void serviceDeleted(UUID actorId, UUID serviceId, String name, String reason);

    void credentialGenerated(UUID actorId, UUID serviceId, String label, String prefix);

    void processPermissionsReplaced(UUID actorId, UUID serviceId, Set<UUID> processDefinitionIds, String reason);

    void topicPermissionsReplaced(UUID actorId, UUID serviceId, Set<String> topicNames, String reason);
}
EOF

# -----------------------------------------------------------------------------
# 3. TẦNG INTEGRATION - INFRASTRUCTURE ADAPTER: IntegrationAuditAdapter
# -----------------------------------------------------------------------------
mkdir -p src/main/java/com/workflowplatform/core/integration/infrastructure/audit
cat << 'EOF' > src/main/java/com/workflowplatform/core/integration/infrastructure/audit/IntegrationAuditAdapter.java
package com.workflowplatform.core.integration.infrastructure.audit;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.integration.application.port.out.IntegrationAuditPort;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adapter triển khai IntegrationAuditPort kết nối trung tâm qua AuditLogWriter
 * (Thiết kế hoàn toàn đồng bộ với TeamAuditAdapter / UserAuditAdapter trong identityaccess).
 */
public final class IntegrationAuditAdapter implements IntegrationAuditPort {

    private static final Logger log = LoggerFactory.getLogger(IntegrationAuditAdapter.class);

    private final AuditLogWriter auditLogWriter;

    public IntegrationAuditAdapter(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = Objects.requireNonNull(auditLogWriter, "auditLogWriter");
    }

    @Override
    public void serviceRegistered(
            UUID actorId,
            UUID serviceId,
            String name,
            String displayName,
            Map<String, Object> details,
            String ipAddress,
            String userAgent) {
        log.info("audit_action=service.register actorId={} serviceId={} name={}", actorId, serviceId, name);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.register",
                "service",
                serviceId.toString(),
                displayName,
                null,
                details,
                "Satellite service registered successfully in inactive status",
                ipAddress,
                userAgent
        ));
    }

    @Override
    public void serviceUpdated(
            UUID actorId,
            UUID serviceId,
            String displayName,
            Map<String, Object> beforeState,
            Map<String, Object> afterState,
            String ipAddress,
            String userAgent) {
        log.info("audit_action=service.update actorId={} serviceId={} displayName={}", actorId, serviceId, displayName);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.update",
                "service",
                serviceId.toString(),
                displayName,
                beforeState,
                afterState,
                "Service details updated",
                ipAddress,
                userAgent
        ));
    }

    @Override
    public void serviceActivated(UUID actorId, UUID serviceId, String displayName, String reason) {
        log.info("audit_action=service.activate actorId={} serviceId={} reason={}", actorId, serviceId, reason);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.activate",
                "service",
                serviceId.toString(),
                displayName,
                Map.of("status", "inactive"),
                Map.of("status", "active"),
                reason,
                null,
                null
        ));
    }

    @Override
    public void serviceDeactivated(UUID actorId, UUID serviceId, String displayName, String reason) {
        log.info("audit_action=service.deactivate actorId={} serviceId={} reason={}", actorId, serviceId, reason);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.deactivate",
                "service",
                serviceId.toString(),
                displayName,
                Map.of("status", "active"),
                Map.of("status", "inactive"),
                reason,
                null,
                null
        ));
    }

    @Override
    public void serviceDeleted(UUID actorId, UUID serviceId, String name, String reason) {
        log.info("audit_action=service.delete actorId={} serviceId={} name={} reason={}", actorId, serviceId, name, reason);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.delete",
                "service",
                serviceId.toString(),
                name,
                Map.of("deleted", false),
                Map.of("deleted", true, "status", "deleted"),
                reason,
                null,
                null
        ));
    }

    @Override
    public void credentialGenerated(UUID actorId, UUID serviceId, String label, String prefix) {
        log.info("audit_action=service.credential_generate actorId={} serviceId={} prefix={}", actorId, serviceId, prefix);

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.credential_generate",
                "service_credential",
                serviceId.toString(),
                label,
                null,
                Map.of("serviceId", serviceId.toString(), "apiKeyPrefix", prefix, "status", "active"),
                "New API Key generated for service",
                null,
                null
        ));
    }

    @Override
    public void processPermissionsReplaced(UUID actorId, UUID serviceId, Set<UUID> processDefinitionIds, String reason) {
        log.info("audit_action=service.process_permission_grant actorId={} serviceId={} count={}", actorId, serviceId, processDefinitionIds.size());

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.process_permission_grant",
                "service",
                serviceId.toString(),
                serviceId.toString(),
                null,
                Map.of("processDefinitionIds", processDefinitionIds),
                reason,
                null,
                null
        ));
    }

    @Override
    public void topicPermissionsReplaced(UUID actorId, UUID serviceId, Set<String> topicNames, String reason) {
        log.info("audit_action=service.topic_permission_grant actorId={} serviceId={} count={}", actorId, serviceId, topicNames.size());

        auditLogWriter.write(AppendAuditLogCommand.forUserAction(
                actorId,
                "service.topic_permission_grant",
                "service",
                serviceId.toString(),
                serviceId.toString(),
                null,
                Map.of("topicNames", topicNames),
                reason,
                null,
                null
        ));
    }
}
EOF

# -----------------------------------------------------------------------------
# 4. TẦNG INTEGRATION - USE CASE HANDLER: RegisterServiceHandler (Tiêm IntegrationAuditPort)
# -----------------------------------------------------------------------------
mkdir -p src/main/java/com/workflowplatform/core/integration/application/usecase
cat << 'EOF' > src/main/java/com/workflowplatform/core/integration/application/usecase/RegisterServiceHandler.java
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
EOF

# -----------------------------------------------------------------------------
# 5. TẦNG INTEGRATION - WIRING CONFIG: IntegrationAuditConfig & IntegrationTransactionConfig
# -----------------------------------------------------------------------------
mkdir -p src/main/java/com/workflowplatform/core/integration/wiring
cat << 'EOF' > src/main/java/com/workflowplatform/core/integration/wiring/IntegrationAuditConfig.java
package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.integration.application.port.out.IntegrationAuditPort;
import com.workflowplatform.core.integration.infrastructure.audit.IntegrationAuditAdapter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationAuditConfig {

    @Bean
    public IntegrationAuditPort integrationAuditPort(AuditLogWriter auditLogWriter) {
        return new IntegrationAuditAdapter(auditLogWriter);
    }
}
EOF

cat << 'EOF' > src/main/java/com/workflowplatform/core/integration/wiring/IntegrationTransactionConfig.java
package com.workflowplatform.core.integration.wiring;

import com.workflowplatform.core.integration.application.mapper.ServiceCredentialViewMapper;
import com.workflowplatform.core.integration.application.mapper.ServiceViewMapper;
import com.workflowplatform.core.integration.application.port.in.*;
import com.workflowplatform.core.integration.application.port.out.*;
import com.workflowplatform.core.integration.application.usecase.*;
import com.workflowplatform.core.integration.domain.policy.*;
import com.workflowplatform.core.integration.infrastructure.transaction.*;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IntegrationTransactionConfig {

    @Bean
    public RegisterServiceUseCase registerServiceUseCase(
            ServiceRepositoryPort services,
            EnvironmentResolverPort environments,
            TeamLookupPort teams,
            ServiceRegistrationPolicy policy,
            IntegrationAuditPort audit,
            ServiceViewMapper mapper,
            ClockPort clockPort) {
        return new TransactionalRegisterServiceUseCase(
                new RegisterServiceHandler(services, environments, teams, policy, audit, mapper, clockPort));
    }

    @Bean
    public UpdateServiceUseCase updateServiceUseCase(ServiceRepositoryPort services, EnvironmentResolverPort environments,
            ServiceViewMapper mapper, Clock integrationClock) {
        return new TransactionalUpdateServiceUseCase(new UpdateServiceHandler(services, environments, mapper, integrationClock));
    }

    @Bean
    public ActivateServiceUseCase activateServiceUseCase(ServiceRepositoryPort services, EnvironmentResolverPort environments,
            ServiceLifecyclePolicy policy, ServiceViewMapper mapper, Clock integrationClock) {
        return new TransactionalActivateServiceUseCase(new ActivateServiceHandler(services, environments, policy, mapper, integrationClock));
    }

    @Bean
    public DeactivateServiceUseCase deactivateServiceUseCase(ServiceRepositoryPort services, EnvironmentResolverPort environments,
            ServiceViewMapper mapper, Clock integrationClock) {
        return new TransactionalDeactivateServiceUseCase(new DeactivateServiceHandler(services, environments, mapper, integrationClock));
    }

    @Bean
    public DeleteServiceUseCase deleteServiceUseCase(ServiceRepositoryPort services, EnvironmentResolverPort environments,
            ServiceLifecyclePolicy policy, Clock integrationClock) {
        return new TransactionalDeleteServiceUseCase(new DeleteServiceHandler(services, environments, policy, integrationClock));
    }

    @Bean
    public GenerateServiceCredentialUseCase generateServiceCredentialUseCase(ServiceRepositoryPort services,
            ServiceCredentialRepositoryPort credentials, EnvironmentResolverPort environments, ApiKeyHashPort apiKeys,
            ServiceCredentialPolicy policy, Clock integrationClock) {
        return new TransactionalGenerateServiceCredentialUseCase(new GenerateServiceCredentialHandler(
                services, credentials, environments, apiKeys, policy, integrationClock));
    }

    @Bean
    public ReplaceServiceProcessPermissionsUseCase replaceServiceProcessPermissionsUseCase(ServiceRepositoryPort services,
            ServiceProcessPermissionRepositoryPort permissions, EnvironmentResolverPort environments, ServicePermissionPolicy policy) {
        return new TransactionalReplaceServiceProcessPermissionsUseCase(new ReplaceServiceProcessPermissionsHandler(
                services, permissions, environments, policy));
    }

    @Bean
    public ReplaceServiceTopicPermissionsUseCase replaceServiceTopicPermissionsUseCase(ServiceRepositoryPort services,
            ServiceTopicPermissionRepositoryPort permissions, EnvironmentResolverPort environments, ServicePermissionPolicy policy) {
        return new TransactionalReplaceServiceTopicPermissionsUseCase(new ReplaceServiceTopicPermissionsHandler(
                services, permissions, environments, policy));
    }

    @Bean
    public ListServicesUseCase listServicesUseCase(ServiceQueryPort queries) {
        return new TransactionalListServicesUseCase(new ListServicesHandler(queries));
    }

    @Bean
    public GetServiceByIdUseCase getServiceByIdUseCase(ServiceQueryPort queries) {
        return new TransactionalGetServiceByIdUseCase(new GetServiceByIdHandler(queries));
    }

    @Bean
    public LookupServicesUseCase lookupServicesUseCase(ServiceQueryPort queries) {
        return new TransactionalLookupServicesUseCase(new LookupServicesHandler(queries));
    }

    @Bean
    public ListServiceCredentialsUseCase listServiceCredentialsUseCase(ServiceCredentialRepositoryPort credentials,
            ServiceCredentialViewMapper mapper) {
        return new TransactionalListServiceCredentialsUseCase(new ListServiceCredentialsHandler(credentials, mapper));
    }

    @Bean
    public ListServiceHealthChecksUseCase listServiceHealthChecksUseCase(ServiceHealthCheckRepositoryPort healthChecks) {
        return new TransactionalListServiceHealthChecksUseCase(new ListServiceHealthChecksHandler(healthChecks));
    }

    @Bean
    public ListServiceProcessPermissionsUseCase listServiceProcessPermissionsUseCase(ServiceProcessPermissionRepositoryPort permissions) {
        return new TransactionalListServiceProcessPermissionsUseCase(new ListServiceProcessPermissionsHandler(permissions));
    }

    @Bean
    public ListServiceTopicPermissionsUseCase listServiceTopicPermissionsUseCase(ServiceTopicPermissionRepositoryPort permissions) {
        return new TransactionalListServiceTopicPermissionsUseCase(new ListServiceTopicPermissionsHandler(permissions));
    }
}
EOF

echo "================================================================================"
echo "==> HOÀN TẤT ĐỒNG BỘ 100% CẤU TRÚC AUDIT VỚI IDENTITYACCESS THÀNH CÔNG!"
echo "================================================================================"