package com.workflowplatform.core.systemconfig.application.usecase;

import com.workflowplatform.core.auditlog.application.command.AppendAuditLogCommand;
import com.workflowplatform.core.auditlog.application.port.in.AuditLogWriter;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import com.workflowplatform.core.shared.application.port.out.ClockPort;
import com.workflowplatform.core.systemconfig.application.command.UpdateSystemConfigCommand;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.application.port.in.UpdateSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.out.CurrentActorPort;
import com.workflowplatform.core.systemconfig.application.port.out.SystemConfigRepositoryPort;
import com.workflowplatform.core.systemconfig.application.port.out.ZeebeTopologyPort;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigUpdateResult;
import com.workflowplatform.core.systemconfig.domain.model.SystemConfiguration;
import com.workflowplatform.core.systemconfig.domain.policy.SystemConfigPolicy;
import com.workflowplatform.core.systemconfig.domain.valueobject.ConfigKey;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UpdateSystemConfigHandler implements UpdateSystemConfigUseCase {
  private final SystemConfigRepositoryPort repository;
  private final EnvironmentResolver environments;
  private final CurrentActorPort actors;
  private final ZeebeTopologyPort zeebe;
  private final AuditLogWriter audit;
  private final SystemConfigPolicy policy;
  private final Set<ConfigKey> secretKeys;
  private final ClockPort clock;

  @Override
  public SystemConfigUpdateResult execute(UpdateSystemConfigCommand command) {
    UUID environmentId = environments.resolve(command.environment());
    policy
        .firstDisallowedKey(
            command.group(),
            command.configs().stream().map(UpdateSystemConfigCommand.Item::key).toList())
        .ifPresent(
            key -> {
              throw BusinessException.of(
                  ErrorCode.UNKNOWN_CONFIG_KEY, "Unknown config key: " + key.value());
            });

    Map<String, String> previousValues = new HashMap<>();
    for (var item : command.configs()) {
      repository
          .find(environmentId, command.group(), item.key())
          .map(SystemConfiguration::versionedValue)
          .map(value -> value.current())
          .filter(java.util.Objects::nonNull)
          .ifPresent(value -> previousValues.put(item.key().value(), value.value()));
    }

    var connectionTest =
        new SystemConfigUpdateResult.ConnectionTestResult(false, false, null, null);
    if (policy.shouldTestConnection(command.group(), command.testConnectionBeforeSave())) {
      var result = zeebe.check();
      if (!result.success()) {
        throw BusinessException.of(
            ErrorCode.CONNECTION_TEST_FAILED,
            "Zeebe Gateway connection test failed: " + result.error());
      }
      connectionTest =
          new SystemConfigUpdateResult.ConnectionTestResult(
              true, true, (int) result.latencyMs(), null);
    }

    UUID actorId = actors.requireActorId();
    Instant changedAt = clock.now();
    List<String> updatedKeys = new ArrayList<>();
    for (var item : command.configs()) {
      SystemConfiguration current =
          repository
              .find(environmentId, command.group(), item.key())
              .orElseGet(
                  () ->
                      SystemConfiguration.createEmpty(environmentId, command.group(), item.key()));
      repository.save(
          current.changeValue(item.value(), secretKeys.contains(item.key()), actorId, changedAt));
      updatedKeys.add(item.key().value());
    }

    audit.write(
        AppendAuditLogCommand.forUserAction(
            environmentId,
            actorId,
            "config.update",
            "system_config",
            command.group().value(),
            command.group().value(),
            Map.of("configs", previousValues),
            Map.of("configs", command.configs()),
            command.reason(),
            null,
            null));

    return new SystemConfigUpdateResult(updatedKeys, connectionTest, actorId, clock.now());
  }
}
