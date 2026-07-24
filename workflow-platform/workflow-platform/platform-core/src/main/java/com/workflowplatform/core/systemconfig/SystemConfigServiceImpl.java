package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.audit.AuditLogWriter;
import com.workflowplatform.core.common.environment.EnvironmentResolver;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.infrastructure.security.AuthContextService;
import com.workflowplatform.core.infrastructure.security.CurrentUser;
import com.workflowplatform.core.infrastructure.zeebe.ZeebeCommandService;
import com.workflowplatform.core.infrastructure.zeebe.dto.TopologyResult;
import com.workflowplatform.core.systemconfig.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

/**
 * Service implementation for managing system configurations.
 */
@Service
@RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {

    private static final Map<String, Set<String>> WHITELIST = Map.of(
                    "infrastructure", Set.of("zeebe.grpc.address", "zeebe.client.security.plaintext",
                                    "zeebe.client.security.cert_path", "operate.rest.base_url"),
                    "engine", Set.of("zeebe.auth.type", "zeebe.oauth.token_url", "zeebe.oauth.client_id",
                                    "zeebe.oauth.client_secret", "zeebe.oauth.audience",
                                    "zeebe.job.default_timeout_ms"),
                    "security", Set.of("token.ttl_minutes", "password.min_length", "account.lockout_attempts"),
                    "communication", Set.of("smtp.host", "smtp.port"));

    private final SystemConfigRepository systemConfigRepository;
    private final com.workflowplatform.core.backgroundjob.BackgroundJobRepository backgroundJobRepository;
    private final ZeebeCommandService zeebeCommandService;
    private final EnvironmentResolver environmentResolver;
    private final AuthContextService authContextService;
    private final AuditLogWriter auditLogWriter;

    @Value("${platform.security.secret-config-keys:zeebe.oauth.client_secret}")
    private String secretKeysCsv;

    @Override
    @Transactional
    public SystemConfigResponse update(String environment, UpdateSystemConfigRequest request) {
            UUID environmentId = environmentResolver.resolve(environment);
            Set<String> allowedKeys = WHITELIST.getOrDefault(request.getGroup(), Set.of());
            for (var config : request.getConfigs()) {
                    if (!allowedKeys.contains(config.getKey())) {
                            throw BusinessException.of(ErrorCode.UNKNOWN_CONFIG_KEY,
                                            "Unknown config key: " + config.getKey());
                    }
            }

            Map<String, String> previousValues = new HashMap<>();
            for (var config : request.getConfigs()) {
                    systemConfigRepository
                                    .findByEnvironmentIdAndConfigGroupAndConfigKey(environmentId,
                                                    request.getGroup(), config.getKey())
                                    .ifPresent(existing -> previousValues.put(config.getKey(),
                                                    existing.getConfigValue()));
            }

            SystemConfigResponse.ConnectionTestResult connectionTestResult = SystemConfigResponse.ConnectionTestResult
                            .builder()
                            .tested(false)
                            .success(false)
                            .build();

            boolean shouldTest = "infrastructure".equals(request.getGroup())
                            && (request.getTestConnectionBeforeSave() == null
                                            || request.getTestConnectionBeforeSave());
            if (shouldTest) {
                    TopologyResult result = zeebeCommandService.checkTopology();
                    if (!result.success()) {
                            throw BusinessException.of(ErrorCode.CONNECTION_TEST_FAILED,
                                            "Zeebe Gateway connection test failed: " + result.error());
                    }
                    connectionTestResult = SystemConfigResponse.ConnectionTestResult.builder()
                                    .tested(true)
                                    .success(true)
                                    .latencyMs((int) result.latencyMs())
                                    .build();
            }

            CurrentUser currentUser = authContextService.requireCurrentUser();
            Set<String> secretKeys = Set.of(secretKeysCsv.split(","));
            List<String> updatedKeys = new ArrayList<>();
            for (var config : request.getConfigs()) {
                    SystemConfigEntity entity = systemConfigRepository
                                    .findByEnvironmentIdAndConfigGroupAndConfigKey(environmentId,
                                                    request.getGroup(), config.getKey())
                                    .orElseGet(SystemConfigEntity::new);
                    entity.setEnvironmentId(environmentId);
                    entity.setConfigGroup(request.getGroup());
                    entity.setConfigKey(config.getKey());
                    entity.setPreviousValue(entity.getConfigValue());
                    entity.setConfigValue(config.getValue());

                    entity.setSecret(secretKeys.contains(config.getKey()));
                    entity.setVersion(entity.getVersion() + 1);
                    entity.setUpdatedBy(currentUser.getId());
                    entity.setUpdatedAt(Instant.now());
                    systemConfigRepository.save(entity);
                    updatedKeys.add(config.getKey());
            }

            auditLogWriter.write(environmentId, "config.update", "system_config", request.getGroup(),
                            request.getGroup(),
                            Map.of("configs", previousValues), Map.of("configs", request.getConfigs()),
                            request.getReason());

            SystemConfigResponse response = new SystemConfigResponse();
            response.setUpdatedKeys(updatedKeys);
            response.setConnectionTestResult(connectionTestResult);
            response.setUpdatedBy(currentUser.getId());
            response.setUpdatedAt(Instant.now());
            return response;
    }

    @Override
    public ExportConfigResponse export(String environment, ExportConfigRequest request) {
            UUID environmentId = environmentResolver.resolve(environment);
            boolean includeSecrets = request != null && Boolean.TRUE.equals(request.getIncludeSecrets());
            List<SystemConfigEntity> configs = systemConfigRepository.findByEnvironmentId(environmentId);

            Map<String, Object> exported = new HashMap<>();
            for (SystemConfigEntity config : configs) {
                    String value = (config.isSecret() && !includeSecrets) ? "***MASKED***"
                                    : config.getConfigValue();
                    exported.put(config.getConfigGroup() + "." + config.getConfigKey(), value);
            }

            auditLogWriter.write(environmentId, "config.export", "system_config", "all", null, null,
                            Map.of("includeSecrets", includeSecrets), null);

            ExportConfigResponse response = new ExportConfigResponse();
            response.setExportedAt(Instant.now());
            response.setConfig(exported);
            return response;
    }

    @Override
    @Transactional
    public Map<String, Object> restore(String environment, RestoreConfigRequest request) {
            UUID environmentId = environmentResolver.resolve(environment);
            Set<String> allAllowedKeys = new HashSet<>();
            WHITELIST.values().forEach(allAllowedKeys::addAll);
            List<String> incompatibleKeys = request.getConfig().keySet().stream()
                            .map(k -> k.contains(".") ? k.substring(k.indexOf('.') + 1) : k)
                            .filter(k -> !allAllowedKeys.contains(k)).toList();
            if (!incompatibleKeys.isEmpty()) {
                    throw BusinessException.of(ErrorCode.RESTORE_FORMAT_INCOMPATIBLE,
                                    "Incompatible config keys: " + incompatibleKeys);
            }

            Map<String, Object> toCreate = new HashMap<>();
            Map<String, Object> toUpdate = new HashMap<>();
            for (var entry : request.getConfig().entrySet()) {
                    String[] parts = entry.getKey().split("\\.", 2); // Khai báo đúng 4 dấu gạch chéo thoát ở đây
                    var existing = systemConfigRepository.findByEnvironmentIdAndConfigGroupAndConfigKey(
                                    environmentId, parts[0], parts[1]);
                    if (existing.isPresent())
                            toUpdate.put(entry.getKey(), entry.getValue());
                    else
                            toCreate.put(entry.getKey(), entry.getValue());
            }

            if (request.getDryRun() == null || request.getDryRun()) {
                    return Map.of("dryRun", true, "toCreate", toCreate, "toUpdate", toUpdate);
            }

            CurrentUser currentUser = authContextService.requireCurrentUser();
            var job = new com.workflowplatform.core.backgroundjob.BackgroundJobEntity();
            job.setJobType("config_restore");
            job.setStatus("queued");
            job.setPayload(request.getConfig());
            job.setCreatedBy(currentUser.getId());
            job.setCreatedAt(Instant.now());
            backgroundJobRepository.save(job);

            auditLogWriter.write(environmentId, "config.restore", "system_config", "all", null, null,
                            Map.of("toCreate", toCreate.size(), "toUpdate", toUpdate.size()), request.getReason());

            return Map.of("jobId", job.getId(), "status", "queued");
    }
}
