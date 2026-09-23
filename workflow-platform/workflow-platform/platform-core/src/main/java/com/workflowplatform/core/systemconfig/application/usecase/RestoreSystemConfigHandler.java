package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.application.command.CreateBackgroundJobCommand;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.backgroundjob.domain.valueobject.BackgroundJobType;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.systemconfig.application.command.RestoreSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.application.port.in.RestoreSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.CurrentActorPort;
import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigRepositoryPort;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigRestoreResult;
import com.workflowplatform.core.systemconfig.domain.policy.SystemConfigPolicy;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.domain.valueobject.QualifiedConfigKey;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RestoreSystemConfigHandler implements RestoreSystemConfigUseCase {
    private final SystemConfigRepositoryPort repository;
    private final EnvironmentResolver environments;
    private final CurrentActorPort actors;
    private final CreateBackgroundJobUseCase jobs;
    private final AuditLogWriter audit;
    private final SystemConfigPolicy policy;
    private final Clock clock;

    public RestoreSystemConfigHandler(
            SystemConfigRepositoryPort repository,
            EnvironmentResolver environments,
            CurrentActorPort actors,
            CreateBackgroundJobUseCase jobs,
            AuditLogWriter audit,
            SystemConfigPolicy policy,
            Clock clock) {
        this.repository = repository;
        this.environments = environments;
        this.actors = actors;
        this.jobs = jobs;
        this.audit = audit;
        this.policy = policy;
        this.clock = clock;
    }

    @Override
    public SystemConfigRestoreResult execute(RestoreSystemConfigCommand command) {
        UUID environmentId = environments.resolve(command.environment());
        List<QualifiedConfigKey> keys = command.config().keySet().stream()
                .map(QualifiedConfigKey::parse)
                .toList();
        List<ConfigKey> incompatibleKeys = policy.incompatibleRestoreKeys(keys);
        if (!incompatibleKeys.isEmpty()) {
            throw BusinessException.of(
                    ErrorCode.RESTORE_FORMAT_INCOMPATIBLE,
                    "Incompatible config keys: "
                            + incompatibleKeys.stream().map(ConfigKey::value).toList());
        }

        Map<String, Object> toCreate = new HashMap<>();
        Map<String, Object> toUpdate = new HashMap<>();
        for (Map.Entry<String, Object> entry : command.config().entrySet()) {
            QualifiedConfigKey key = QualifiedConfigKey.parse(entry.getKey());
            if (repository.find(environmentId, key.group(), key.key()).isPresent()) {
                toUpdate.put(entry.getKey(), entry.getValue());
            } else {
                toCreate.put(entry.getKey(), entry.getValue());
            }
        }

        if (command.dryRun() == null || command.dryRun()) {
            return new SystemConfigRestoreResult(Map.of(
                    "dryRun", true,
                    "toCreate", toCreate,
                    "toUpdate", toUpdate));
        }

        UUID actorId = actors.requireActorId();
        var job = jobs.create(new CreateBackgroundJobCommand(
                BackgroundJobType.CONFIG_RESTORE,
                command.config(),
                actorId,
                clock.instant()));
        audit.write(AppendAuditLogCommand.forUserAction(
                environmentId, actorId, "config.restore", "system_config", "all", null,
                null, Map.of("toCreate", toCreate.size(), "toUpdate", toUpdate.size()),
                command.reason(), null, null));
        return new SystemConfigRestoreResult(Map.of(
                "jobId", job.jobId(),
                "status", job.status().value()));
    }
}
