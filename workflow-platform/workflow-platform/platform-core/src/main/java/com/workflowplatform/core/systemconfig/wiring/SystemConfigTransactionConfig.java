package com.workflowplatform.core.systemconfig.wiring;

import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.application.port.in.CreateBackgroundJobUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.CreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.application.port.in.ExportSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.GetGlobalSystemConfigValueUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.GlobalSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.ListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.QuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.RestoreSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.SaveGlobalConfigGroupUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.UpdateSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.CurrentActorPort;
import com.workflowplatform.core.systemconfig.application.port.out.EnvironmentRepository;
import com.workflowplatform.core.systemconfig.application.port.out.GlobalSystemConfigRepository;
import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigRepositoryPort;
import com.workflowplatform.core.systemconfig.application.port.out.SystemLogQueryPort;
import com.workflowplatform.core.systemconfig.application.port.out.ZeebeTopologyPort;
import com.workflowplatform.core.systemconfig.application.usecase.CreateEnvironmentHandler;
import com.workflowplatform.core.systemconfig.application.usecase.CreateEnvironmentUseCaseImpl;
import com.workflowplatform.core.systemconfig.application.usecase.ExportSystemConfigHandler;
import com.workflowplatform.core.systemconfig.application.usecase.GetGlobalSystemConfigValueHandler;
import com.workflowplatform.core.systemconfig.application.usecase.GlobalSystemConfigUseCaseImpl;
import com.workflowplatform.core.systemconfig.application.usecase.ListEnvironmentsHandler;
import com.workflowplatform.core.systemconfig.application.usecase.ListEnvironmentsUseCaseImpl;
import com.workflowplatform.core.systemconfig.application.usecase.QuerySystemLogsHandler;
import com.workflowplatform.core.systemconfig.application.usecase.RestoreSystemConfigHandler;
import com.workflowplatform.core.systemconfig.application.usecase.SaveGlobalConfigGroupHandler;
import com.workflowplatform.core.systemconfig.application.usecase.UpdateSystemConfigHandler;
import com.workflowplatform.core.systemconfig.domain.policy.SystemConfigPolicy;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalCreateEnvironmentUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalExportSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalGetGlobalSystemConfigValueUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalGlobalSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalListEnvironmentsUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalQuerySystemLogsUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalRestoreSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalSaveGlobalConfigGroupUseCase;
import com.workflowplatform.core.systemconfig.infrastructure.transaction.TransactionalUpdateSystemConfigUseCase;
import java.time.Clock;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SystemConfigTransactionConfig {
    @Bean
    CreateEnvironmentUseCase createEnvironmentUseCase(EnvironmentRepository environments) {
        return new TransactionalCreateEnvironmentUseCase(new CreateEnvironmentHandler(new CreateEnvironmentUseCaseImpl(environments)));
    }

    @Bean
    ListEnvironmentsUseCase listEnvironmentsUseCase(EnvironmentRepository environments) {
        return new TransactionalListEnvironmentsUseCase(new ListEnvironmentsHandler(new ListEnvironmentsUseCaseImpl(environments)));
    }

    @Bean
    QuerySystemLogsUseCase querySystemLogsUseCase(SystemLogQueryPort queryPort) {
        return new TransactionalQuerySystemLogsUseCase(new QuerySystemLogsHandler(queryPort));
    }

    @Bean
    UpdateSystemConfigUseCase updateSystemConfigUseCase(
            SystemConfigRepositoryPort repository,
            EnvironmentResolver environments,
            CurrentActorPort actors,
            ZeebeTopologyPort zeebe,
            AuditLogWriter audit,
            SystemConfigPolicy policy,
            Set<ConfigKey> systemConfigSecretKeys,
            Clock systemConfigClock) {
        return new TransactionalUpdateSystemConfigUseCase(new UpdateSystemConfigHandler(
                repository, environments, actors, zeebe, audit, policy, systemConfigSecretKeys, systemConfigClock));
    }

    @Bean
    ExportSystemConfigUseCase exportSystemConfigUseCase(
            SystemConfigRepositoryPort repository,
            EnvironmentResolver environments,
            AuditLogWriter audit,
            Clock systemConfigClock) {
        return new TransactionalExportSystemConfigUseCase(new ExportSystemConfigHandler(
                repository, environments, audit, systemConfigClock));
    }

    @Bean
    RestoreSystemConfigUseCase restoreSystemConfigUseCase(
            SystemConfigRepositoryPort repository,
            EnvironmentResolver environments,
            CurrentActorPort actors,
            CreateBackgroundJobUseCase jobs,
            AuditLogWriter audit,
            SystemConfigPolicy policy,
            Clock systemConfigClock) {
        return new TransactionalRestoreSystemConfigUseCase(new RestoreSystemConfigHandler(
                repository, environments, actors, jobs, audit, policy, systemConfigClock));
    }

    @Bean
    GlobalSystemConfigUseCase globalSystemConfigUseCase(GlobalSystemConfigRepository repository, Clock systemConfigClock) {
        return new TransactionalGlobalSystemConfigUseCase(new GlobalSystemConfigUseCaseImpl(repository, systemConfigClock));
    }

    @Bean
    SaveGlobalConfigGroupUseCase saveGlobalConfigGroupUseCase(GlobalSystemConfigUseCase global) {
        return new TransactionalSaveGlobalConfigGroupUseCase(new SaveGlobalConfigGroupHandler(global));
    }

    @Bean
    GetGlobalSystemConfigValueUseCase getGlobalSystemConfigValueUseCase(GlobalSystemConfigUseCase global) {
        return new TransactionalGetGlobalSystemConfigValueUseCase(new GetGlobalSystemConfigValueHandler(global));
    }
}
