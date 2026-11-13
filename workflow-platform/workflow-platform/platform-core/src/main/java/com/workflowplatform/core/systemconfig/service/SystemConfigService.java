package com.workflowplatform.core.systemconfig.service;

import com.workflowplatform.core.auditlog.dto.request.AppendAuditLogRequest;
import com.workflowplatform.core.auditlog.service.AuditLogWriter;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.BackgroundJobReceiptResponse;
import com.workflowplatform.core.backgroundjob.dto.BackgroundJobContracts.CreateBackgroundJobRequest;
import com.workflowplatform.core.backgroundjob.entity.enums.BackgroundJobType;
import com.workflowplatform.core.backgroundjob.service.BackgroundJobService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.ExportSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.RestoreSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemConfigExportResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemConfigRestoreResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemConfigUpdateResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.UpdateSystemConfigRequest;
import com.workflowplatform.core.systemconfig.entity.SystemConfigEntity;
import com.workflowplatform.core.systemconfig.integration.ZeebeTopologyPort;
import com.workflowplatform.core.systemconfig.repository.SystemConfigRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SystemConfigService {

  private static final String RESOURCE_TYPE = "system_config";
  private static final String QUALIFIED_SEPARATOR = ".";
  private static final Map<String, Set<String>> WHITELIST = createWhitelist();

  private final SystemConfigRepository repo;
  private final ZeebeTopologyPort zeebe;
  private final BackgroundJobService jobs;
  private final AuditLogWriter audit;
  private final ClockPort clock;
  private final Set<String> secretKeys;

  public SystemConfigService(
      SystemConfigRepository repo,
      ZeebeTopologyPort zeebe,
      BackgroundJobService jobs,
      AuditLogWriter audit,
      ClockPort clock,
      @Value("${platform.security.secret-config-keys:}") String secretConfigKeysRaw) {
    this.repo = Objects.requireNonNull(repo, "repo");
    this.zeebe = Objects.requireNonNull(zeebe, "zeebe");
    this.jobs = Objects.requireNonNull(jobs, "jobs");
    this.audit = Objects.requireNonNull(audit, "audit");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.secretKeys = parseSecretKeys(secretConfigKeysRaw);
  }

  // ============================================================
  // UPDATE
  // ============================================================

  public SystemConfigUpdateResponse update(
      UUID environmentId, UpdateSystemConfigRequest request, UUID actorId) {

    Objects.requireNonNull(request, "request");

    firstDisallowedKey(
            request.group(),
            request.configs().stream().map(UpdateSystemConfigRequest.Item::key).toList())
        .ifPresent(key -> {
          throw BusinessException.of(ErrorCode.UNKNOWN_CONFIG_KEY, "Unknown config key: " + key);
        });

    Map<String, String> previousValues = new HashMap<>();
    for (var item : request.configs()) {
      repo.findByEnvironmentAndGroupAndKey(environmentId, request.group(), item.key())
          .map(SystemConfigEntity::getConfigValue)
          .ifPresent(v -> previousValues.put(item.key(), v));
    }

    SystemConfigUpdateResponse.ConnectionTestResult connectionTest =
        new SystemConfigUpdateResponse.ConnectionTestResult(false, false, null, null);

    if (shouldTestConnection(request.group(), request.testConnectionBeforeSave())) {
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
  // EXPORT
  // ============================================================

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
  // RESTORE
  // ============================================================

  public SystemConfigRestoreResponse restore(
      UUID environmentId, RestoreSystemConfigRequest request, UUID actorId) {

    Objects.requireNonNull(request, "request");

    List<String> incompatible = incompatibleRestoreKeys(request.config().keySet());
    if (!incompatible.isEmpty()) {
      throw BusinessException.of(
          ErrorCode.RESTORE_FORMAT_INCOMPATIBLE, "Incompatible config keys: " + incompatible);
    }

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

    if (request.dryRun() == null || request.dryRun()) {
      return new SystemConfigRestoreResponse(
          Map.of("dryRun", true, "toCreate", toCreate, "toUpdate", toUpdate));
    }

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
  // GET GLOBAL VALUE
  // ============================================================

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
  // POLICY — inlined từ SystemConfigPolicy
  // ============================================================

  private static Optional<String> firstDisallowedKey(String group, Collection<String> keys) {
    Set<String> allowed = WHITELIST.getOrDefault(group, Set.of());
    return keys.stream().filter(key -> !allowed.contains(key)).findFirst();
  }

  private static List<String> incompatibleRestoreKeys(Collection<String> qualifiedKeys) {
    return qualifiedKeys.stream()
        .map(SystemConfigService::parseQualified)
        .filter(Optional::isPresent)
        .map(Optional::get)
        .filter(parsed -> {
          Set<String> allowed = WHITELIST.getOrDefault(parsed.group(), Set.of());
          return !allowed.contains(parsed.key());
        })
        .map(parsed -> parsed.group() + QUALIFIED_SEPARATOR + parsed.key())
        .toList();
  }

  private static boolean shouldTestConnection(String group, Boolean requested) {
    return "infrastructure".equalsIgnoreCase(group) && (requested == null || requested);
  }

  private static Optional<ParsedKey> parseQualified(String raw) {
    if (raw == null || raw.isBlank()) {
      return Optional.empty();
    }
    int sep = raw.indexOf(QUALIFIED_SEPARATOR);
    if (sep <= 0 || sep == raw.length() - 1) {
      return Optional.empty();
    }
    return Optional.of(new ParsedKey(raw.substring(0, sep), raw.substring(sep + 1)));
  }

  private record ParsedKey(String group, String key) {}

  private static Map<String, Set<String>> createWhitelist() {
    Map<String, Set<String>> values = new HashMap<>();

    values.put(
        "infrastructure",
        keys(
            "zeebe.grpc.address",
            "zeebe.client.security.plaintext",
            "zeebe.client.security.cert_path",
            "operate.rest.base_url"));

    values.put(
        "engine",
        keys(
            "zeebe.auth.type",
            "zeebe.oauth.token_url",
            "zeebe.oauth.client_id",
            "zeebe.oauth.client_secret",
            "zeebe.oauth.audience",
            "zeebe.job.default_timeout_ms"));

    values.put(
        "security", keys("token.ttl_minutes", "password.min_length", "account.lockout_attempts"));

    values.put("communication", keys("smtp.host", "smtp.port"));

    values.put("zeebe-export", keys("queue.heap-allocation-pct", "queue.high-watermark-pct"));

    return Map.copyOf(values);
  }

  private static Set<String> keys(String... keys) {
    return Arrays.stream(keys).collect(Collectors.toUnmodifiableSet());
  }

  private static Set<String> parseSecretKeys(String raw) {
    if (raw == null || raw.isBlank()) {
      return Set.of();
    }
    return Set.of(raw.split(","));
  }
}
