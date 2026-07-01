package com.yourplatform.core.systemconfig;

import com.yourplatform.core.common.audit.AuditLogWriter;
import com.yourplatform.core.common.environment.EnvironmentResolver;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.infrastructure.security.AuthContextService;
import com.yourplatform.core.infrastructure.security.CurrentUser;
import com.yourplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.yourplatform.core.infrastructure.zeebe.dto.TopologyResult;
import com.yourplatform.core.systemconfig.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.*;

/** Implements UC-41/UC-42/UC-43 (config update), UC-45 (export) and UC-46 (restore). */
@Service
@RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {

    private static final Map<String, Set<String>> WHITELIST = Map.of(
        "infrastructure", Set.of("zeebe.grpc.address", "zeebe.client.security.plaintext",
            "zeebe.client.security.cert_path", "operate.rest.base_url"),
        "engine", Set.of("zeebe.auth.type", "zeebe.oauth.token_url", "zeebe.oauth.client_id",
            "zeebe.oauth.client_secret", "zeebe.oauth.audience", "zeebe.exporter.kafka_topic",
            "zeebe.job.default_timeout_ms"),
        "security", Set.of("token.ttl_minutes", "password.min_length", "account.lockout_attempts"),
        "communication", Set.of("kafka.bootstrap_servers", "smtp.host", "smtp.port"));

    private final SystemConfigRepository systemConfigRepository;
    private final com.yourplatform.core.backgroundjob.BackgroundJobRepository backgroundJobRepository;
    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Value("${platform.security.secret-config-keys:zeebe.oauth.client_secret}")
    private String secretKeysCsv;

    @Override
    @Transactional
    public SystemConfigResponse update(String environment, UpdateSystemConfigRequest request) {
        // Step 1: resolve environment and validate every key belongs to the group whitelist
        UUID environmentId = environmentResolver.resolve(environment);
        Set<String> allowedKeys = WHITELIST.getOrDefault(request.getGroup(), Set.of());
        for (var config : request.getConfigs()) {
            if (!allowedKeys.contains(config.getKey())) {
                throw BusinessException.of(ErrorCode.UNKNOWN_CONFIG_KEY, "Unknown config key: " + config.getKey());
            }
        }

        // Step 2: back up current values for audit before/after and rollback support
        Map<String, String> previousValues = new HashMap<>();
        for (var config : request.getConfigs()) {
            systemConfigRepository.findByEnvironmentIdAndConfigGroupAndConfigKey(environmentId, request.getGroup(), config.getKey())
            .ifPresent(existing -> previousValues.put(config.getKey(), existing.getConfigValue()));
        }

        // Step 3: test the Zeebe Gateway connection before saving, for infrastructure changes
        Map<String, Object> connectionTestResult = Map.of("tested", false, "success", false);
        boolean shouldTest = "infrastructure".equals(request.getGroup())
        && (request.getTestConnectionBeforeSave() == null || request.getTestConnectionBeforeSave());
        if (shouldTest) {
            TopologyResult result = zeebeCommandService.checkTopology();
            if (!result.success()) {
                throw BusinessException.of(ErrorCode.CONNECTION_TEST_FAILED, "Zeebe Gateway connection test failed: " + result.error());
            }
            connectionTestResult = Map.of("tested", true, "success", true, "latencyMs", result.latencyMs());
        }

        // Step 4: persist each config key with version bump and secret masking rule
        CurrentUser currentUser = authContextService.requireCurrentUser();
        Set<String> secretKeys = Set.of(secretKeysCsv.split(","));
        List<String> updatedKeys = new ArrayList<>();
        for (var config : request.getConfigs()) {
            SystemConfigEntity entity = systemConfigRepository
            .findByEnvironmentIdAndConfigGroupAndConfigKey(environmentId, request.getGroup(), config.getKey())
            .orElseGet(SystemConfigEntity::new);
            entity.setEnvironmentId(environmentId);
            entity.setConfigGroup(request.getGroup());
            entity.setConfigKey(config.getKey());
            entity.setPreviousValue(entity.getConfigValue());
            entity.setConfigValue(config.getValue());
            entity.setIsSecret(secretKeys.contains(config.getKey()));
            entity.setVersion((entity.getVersion() == null ? 0 : entity.getVersion()) + 1);
            entity.setUpdatedBy(currentUser.getId());
            entity.setUpdatedAt(OffsetDateTime.now());
            systemConfigRepository.save(entity);
            updatedKeys.add(config.getKey());
        }

        // Step 5: audit log
        auditLogWriter.write(environmentId, "config.update", "system_config", request.getGroup(), request.getGroup(),
            Map.of("configs", previousValues), Map.of("configs", request.getConfigs()), request.getReason());

        SystemConfigResponse response = new SystemConfigResponse();
        response.setUpdatedKeys(updatedKeys);
        response.setConnectionTestResult(connectionTestResult);
        response.setUpdatedBy(currentUser.getId());
        response.setUpdatedAt(OffsetDateTime.now());
        return response;
    }

    @Override
    public ExportConfigResponse export(String environment, ExportConfigRequest request) {
        // Step 1: resolve environment and load all config rows
        UUID environmentId = environmentResolver.resolve(environment);
        boolean includeSecrets = request != null && Boolean.TRUE.equals(request.getIncludeSecrets());
        List<SystemConfigEntity> configs = systemConfigRepository.findByEnvironmentId(environmentId);

        // Step 2: mask secret values unless explicitly included
        Map<String, Object> exported = new HashMap<>();
        for (SystemConfigEntity config : configs) {
            String value = (Boolean.TRUE.equals(config.getIsSecret()) && !includeSecrets) ? "***MASKED***" : config.getConfigValue();
            exported.put(config.getConfigGroup() + "." + config.getConfigKey(), value);
        }

        // Step 3: audit log
        auditLogWriter.write(environmentId, "config.export", "system_config", "all", null, null,
            Map.of("includeSecrets", includeSecrets), null);

        ExportConfigResponse response = new ExportConfigResponse();
        response.setExportedAt(OffsetDateTime.now());
        response.setConfig(exported);
        return response;
    }

    @Override
    @Transactional
    public Map<String, Object> restore(String environment, RestoreConfigRequest request) {
        // Step 1: resolve environment and validate every key against the current whitelist (rejects old Camunda 7 keys)
        UUID environmentId = environmentResolver.resolve(environment);
        Set<String> allAllowedKeys = new HashSet<>();
        WHITELIST.values().forEach(allAllowedKeys::addAll);
        List<String> incompatibleKeys = request.getConfig().keySet().stream()
        .map(k -> k.contains(".") ? k.substring(k.indexOf('.') + 1) : k)
        .filter(k -> !allAllowedKeys.contains(k)).toList();
        if (!incompatibleKeys.isEmpty()) {
            throw BusinessException.of(ErrorCode.RESTORE_FORMAT_INCOMPATIBLE, "Incompatible config keys: " + incompatibleKeys);
        }

        // Step 2: compute a diff preview against current values
        Map<String, Object> toCreate = new HashMap<>();
        Map<String, Object> toUpdate = new HashMap<>();
        for (var entry : request.getConfig().entrySet()) {
            String[] parts = entry.getKey().split("\\.", 2);
            var existing = systemConfigRepository.findByEnvironmentIdAndConfigGroupAndConfigKey(environmentId, parts[0], parts[1]);
            if (existing.isPresent()) toUpdate.put(entry.getKey(), entry.getValue()); else toCreate.put(entry.getKey(), entry.getValue());
        }

        // Step 3: dry-run just returns the preview, without applying anything
        if (request.getDryRun() == null || request.getDryRun()) {
            return Map.of("dryRun", true, "toCreate", toCreate, "toUpdate", toUpdate);
        }

        // Step 4: real restore — enqueue an async background job applied in one large transaction by the worker
        CurrentUser currentUser = authContextService.requireCurrentUser();
        var job = new com.yourplatform.core.backgroundjob.BackgroundJobEntity();
        job.setJobType("config_restore");
        job.setStatus("queued");
        job.setPayload(request.getConfig().toString());
        job.setCreatedBy(currentUser.getId());
        job.setCreatedAt(OffsetDateTime.now());
        backgroundJobRepository.save(job);

        auditLogWriter.write(environmentId, "config.restore", "system_config", "all", null, null,
            Map.of("toCreate", toCreate.size(), "toUpdate", toUpdate.size()), request.getReason());

        return Map.of("jobId", job.getId(), "status", "queued");
    }
}
