package com.workflowplatform.core.systemconfig.service.impl;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.dto.request.CreateBackgroundJobRequest;
import com.workflowplatform.core.backgroundjob.dto.response.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobCommandService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.dto.request.ExportSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.request.RestoreSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.request.UpdateSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.response.SystemConfigExportResponse;
import com.workflowplatform.core.systemconfig.dto.response.SystemConfigRestoreResponse;
import com.workflowplatform.core.systemconfig.dto.response.SystemConfigUpdateResponse;
import com.workflowplatform.core.systemconfig.entity.SystemConfigEntity;
import com.workflowplatform.core.systemconfig.integration.ZeebeTopologyPort;
import com.workflowplatform.core.systemconfig.policy.SystemConfigPolicy;
import com.workflowplatform.core.systemconfig.repository.SystemConfigRepository;
import com.workflowplatform.core.systemconfig.service.SystemConfigService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SystemConfigServiceImpl implements SystemConfigService {

  private static final String RESOURCE_TYPE = "system_config";

  private final SystemConfigRepository repo;
  private final ZeebeTopologyPort zeebe;
  private final BackgroundJobCommandService jobs;
  private final AuditLogWriter audit;
  private final SystemConfigPolicy policy;
  private final ClockPort clock;
  private final Set<String> secretKeys;

  public SystemConfigServiceImpl(
      SystemConfigRepository repo,
      ZeebeTopologyPort zeebe,
      BackgroundJobCommandService jobs,
      AuditLogWriter audit,
      SystemConfigPolicy policy,
      ClockPort clock,
      @Value("${platform.security.secret-config-keys:}") String secretConfigKeysRaw) {
    this.repo = Objects.requireNonNull(repo, "repo");
    this.zeebe = Objects.requireNonNull(zeebe, "zeebe");
    this.jobs = Objects.requireNonNull(jobs, "jobs");
    this.audit = Objects.requireNonNull(audit, "audit");
    this.policy = Objects.requireNonNull(policy, "policy");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.secretKeys = parseSecretKeys(secretConfigKeysRaw);
  }

  // ============================================================
  // 1. UPDATE
  // ============================================================

  @Override
  public SystemConfigUpdateResponse update(
      UUID environmentId, UpdateSystemConfigRequest request, UUID actorId) {

    Objects.requireNonNull(request, "request");

    // 1. Whitelist validation
    policy
        .firstDisallowedKey(
            request.group(),
            request.configs().stream().map(UpdateSystemConfigRequest.Item::key).toList())
        .ifPresent(
            key -> {
              throw BusinessException.of(
                  ErrorCode.UNKNOWN_CONFIG_KEY, "Unknown config key: " + key);
            });

    // 2. Snapshot previous values
    Map<String, String> previousValues = new HashMap<>();
    for (var item : request.configs()) {
      repo.findByEnvironmentAndGroupAndKey(environmentId, request.group(), item.key())
          .map(SystemConfigEntity::getConfigValue)
          .ifPresent(v -> previousValues.put(item.key(), v));
    }

    // 3. Optional connection test
    SystemConfigUpdateResponse.ConnectionTestResult connectionTest =
        new SystemConfigUpdateResponse.ConnectionTestResult(false, false, null, null);

    if (policy.shouldTestConnection(request.group(), request.testConnectionBeforeSave())) {
      var result = zeebe.check();
      if (!result.success()) {
        throw BusinessException.of(
            ErrorCode.CONNECTION_TEST_FAILED,
            "Zeebe Gateway connection test failed: " + result.error());
      }
      connectionTest =
          new SystemConfigUpdateResponse.ConnectionTestResult(
              true, true, (int) result.latencyMs(), null);
    }

    // 4. Persist
    Instant changedAt = clock.now();
    List<String> updatedKeys = new ArrayList<>();
    for (var item : request.configs()) {
      SystemConfigEntity current =
          repo.findByEnvironmentAndGroupAndKey(environmentId, request.group(), item.key())
              .orElseGet(
                  () -> SystemConfigEntity.createEmpty(environmentId, request.group(), item.key()));

      current.changeValue(item.value(), secretKeys.contains(item.key()), actorId, changedAt);

      repo.save(current);
      updatedKeys.add(item.key());
    }

    // 5. Audit
    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "config.update",
            RESOURCE_TYPE,
            request.group(),
            request.group(),
            Map.of("configs", previousValues),
            Map.of("configs", request.configs()),
            request.reason(),
            null,
            null));

    return new SystemConfigUpdateResponse(updatedKeys, connectionTest, actorId, clock.now());
  }

  // ============================================================
  // 2. EXPORT
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public SystemConfigExportResponse export(UUID environmentId, ExportSystemConfigRequest request) {

    boolean includeSecrets = request != null && request.includeSecretsOrDefault();

    Map<String, Object> values = new HashMap<>();
    for (SystemConfigEntity c : repo.findByEnvironmentId(environmentId)) {
      String key = c.getConfigGroup() + "." + c.getConfigKey();
      values.put(key, c.maskedValue(includeSecrets));
    }

    audit.write(
        AppendAuditLogRequest.forCurrentActorAction(
            environmentId,
            "config.export",
            RESOURCE_TYPE,
            "all",
            null,
            null,
            Map.of("includeSecrets", includeSecrets),
            null));

    return new SystemConfigExportResponse(values, clock.now());
  }

  // ============================================================
  // 3. RESTORE
  // ============================================================

  @Override
  public SystemConfigRestoreResponse restore(
      UUID environmentId, RestoreSystemConfigRequest request, UUID actorId) {

    Objects.requireNonNull(request, "request");

    // 1. Whitelist validation cho restore keys
    List<String> incompatible = policy.incompatibleRestoreKeys(request.config().keySet());
    if (!incompatible.isEmpty()) {
      throw BusinessException.of(
          ErrorCode.RESTORE_FORMAT_INCOMPATIBLE, "Incompatible config keys: " + incompatible);
    }

    // 2. Phân loại create vs update
    Map<String, Object> toCreate = new HashMap<>();
    Map<String, Object> toUpdate = new HashMap<>();

    for (Map.Entry<String, Object> entry : request.config().entrySet()) {
      String[] parts = entry.getKey().split("\\.", 2);
      if (parts.length < 2) continue;

      boolean exists =
          repo.findByEnvironmentAndGroupAndKey(environmentId, parts[0], parts[1]).isPresent();

      if (exists) {
        toUpdate.put(entry.getKey(), entry.getValue());
      } else {
        toCreate.put(entry.getKey(), entry.getValue());
      }
    }

    // 3. Dry-run → chỉ trả summary
    if (request.dryRun() == null || request.dryRun()) {
      return new SystemConfigRestoreResponse(
          Map.of(
              "dryRun", true,
              "toCreate", toCreate,
              "toUpdate", toUpdate));
    }

    // 4. Enqueue background job
    BackgroundJobReceiptResponse receipt =
        jobs.create(
            new CreateBackgroundJobRequest(
                BackgroundJobType.CONFIG_RESTORE.dbValue(), request.config()),
            actorId);
    UUID jobId = receipt.jobId();

    audit.write(
        AppendAuditLogRequest.forUserAction(
            environmentId,
            actorId,
            "config.restore",
            RESOURCE_TYPE,
            "all",
            null,
            null,
            Map.of("toCreate", toCreate.size(), "toUpdate", toUpdate.size()),
            request.reason(),
            null,
            null));

    return new SystemConfigRestoreResponse(Map.of("jobId", jobId, "status", "queued"));
  }

  // ============================================================
  // 4. GET GLOBAL VALUE
  // ============================================================

  @Override
  @Transactional(readOnly = true)
  public Optional<String> getGlobalValue(String key) {
    if (key == null || key.isBlank()) {
      return Optional.empty();
    }
    return repo.findByEnvironmentIdIsNullAndConfigKey(key)
        .filter(c -> !c.isSecret())
        .map(SystemConfigEntity::getConfigValue);
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static Set<String> parseSecretKeys(String raw) {
    if (raw == null || raw.isBlank()) {
      return Set.of();
    }
    return Set.of(raw.split(","));
  }
}
