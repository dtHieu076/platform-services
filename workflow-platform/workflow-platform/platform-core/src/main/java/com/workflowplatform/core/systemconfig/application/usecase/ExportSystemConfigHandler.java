package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.application.port.in.ExportSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigRepositoryPort;
import com.workflowplatform.core.systemconfig.application.query.ExportSystemConfigQuery;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigExportResult;
import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.valueobject.QualifiedConfigKey;
import java.time.Clock;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ExportSystemConfigHandler implements ExportSystemConfigUseCase {
    private final SystemConfigRepositoryPort repository;
    private final EnvironmentResolver environments;
    private final AuditLogWriter audit;
    private final Clock clock;

    public ExportSystemConfigHandler(
            SystemConfigRepositoryPort repository,
            EnvironmentResolver environments,
            AuditLogWriter audit,
            Clock clock) {
        this.repository = repository;
        this.environments = environments;
        this.audit = audit;
        this.clock = clock;
    }

    @Override
    public SystemConfigExportResult execute(ExportSystemConfigQuery query) {
        UUID environmentId = environments.resolve(query.environment());
        Map<String, Object> values = new HashMap<>();
        for (SystemConfiguration configuration : repository.findByEnvironment(environmentId)) {
            var versioned = configuration.versionedValue();
            String exportedValue = versioned.current() == null
                    ? null
                    : versioned.current().masked(versioned.secret(), query.includeSecrets());
            values.put(new QualifiedConfigKey(configuration.group(), configuration.key()).value(), exportedValue);
        }
        audit.write(AppendAuditLogCommand.forCurrentActorAction(
                environmentId, "config.export", "system_config", "all", null,
                null, Map.of("includeSecrets", query.includeSecrets()), null));
        return new SystemConfigExportResult(values, clock.instant());
    }
}
