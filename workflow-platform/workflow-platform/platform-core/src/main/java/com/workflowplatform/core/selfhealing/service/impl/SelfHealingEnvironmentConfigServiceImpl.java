package com.workflowplatform.core.selfhealing.service.impl;

import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.FeatureFlagResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.PerformanceAlertConfigDto;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.PolicyConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.RedactionConfigResponse;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateFeatureFlagRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdatePolicyConfigRequest;
import com.workflowplatform.core.selfhealing.api.dto.ConfigContracts.UpdateRedactionConfigRequest;
import com.workflowplatform.core.selfhealing.domain.agent.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.agent.enums.AgentSessionStatus;
import com.workflowplatform.core.selfhealing.domain.platform.entity.SelfHealingEnvironmentConfigEntity;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.selfhealing.repository.SelfHealingEnvironmentConfigRepository;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SelfHealingEnvironmentConfigServiceImpl
    implements SelfHealingEnvironmentConfigService {

  private static final List<String> VALID_ACTIONS =
      List.of(
          "retry_incident", "update_variable", "terminate_instance", "move_token", "call_webhook");

  private final SelfHealingEnvironmentConfigRepository repo;
  private final ClockPort clock;
  private final AgentSessionRepository agentSessions;

  @Override
  public SelfHealingEnvironmentConfigEntity getOrCreate(UUID environmentId) {
    Objects.requireNonNull(environmentId, "environmentId");
    return repo.findByEnvironmentId(environmentId)
        .orElseGet(() -> {
          try {
            return repo.save(
                SelfHealingEnvironmentConfigEntity.defaultFor(environmentId, clock.now()));
          } catch (DataIntegrityViolationException ex) {
            // Race: 2 threads cùng tạo default → lấy cái đã tồn tại
            return repo.findByEnvironmentId(environmentId)
                .orElseThrow(() ->
                    new IllegalStateException("Failed to create default environment config", ex));
          }
        });
  }

  @Override
  @Transactional(readOnly = true)
  public PerformanceAlertConfigDto getPerformanceAlertConfig(UUID environmentId) {
    var e = getOrCreate(environmentId);
    return toAlertConfig(e.getPerformanceAlertConfig());
  }

  @Override
  public PerformanceAlertConfigDto updatePerformanceAlertConfig(
      UUID environmentId, PerformanceAlertConfigDto req) {
    if (req == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_REQUEST_REQUIRED");
    }
    var e = getOrCreate(environmentId);
    Map<String, Object> data = new LinkedHashMap<>();
    data.put("enabled", req.enabled());
    data.put("channels", req.channels());
    data.put("webhookIds", req.webhookIds().stream().map(UUID::toString).toList());
    data.put("minSeverity", req.minSeverity());
    e.setPerformanceAlertConfig(Map.copyOf(data));
    e.touch(clock.now());
    repo.save(e);
    return toAlertConfig(e.getPerformanceAlertConfig());
  }

  private static PerformanceAlertConfigDto toAlertConfig(Map<String, Object> raw) {
    if (raw == null || raw.isEmpty()) {
      return new PerformanceAlertConfigDto(true, List.of(), List.of(), "NEW");
    }
    boolean enabled = Boolean.TRUE.equals(raw.get("enabled"));
    List<String> channels =
        raw.get("channels") instanceof List<?> l
            ? l.stream().map(String::valueOf).toList()
            : List.of();
    List<UUID> webhookIds =
        raw.get("webhookIds") instanceof List<?> l
            ? l.stream()
                .map(String::valueOf)
                .map(s -> {
                  try {
                    return UUID.fromString(s);
                  } catch (IllegalArgumentException ex) {
                    return null;
                  }
                })
                .filter(java.util.Objects::nonNull)
                .toList()
            : List.of();
    String sev = String.valueOf(raw.getOrDefault("minSeverity", "NEW"));
    return new PerformanceAlertConfigDto(enabled, channels, webhookIds, sev);
  }

  // ─────────────────────────────────────────────────────────────
  // Policy
  // ─────────────────────────────────────────────────────────────
  @Override
  @Transactional(readOnly = true)
  public ConfigContracts.AutonomyProgressionResponse getAutonomyProgression(UUID environmentId) {
    var cfg = getOrCreate(environmentId);
    int currentLevel = cfg.getAutonomyLevel();

    Instant since = clock.now().minusSeconds(30L * 24 * 3600);

    List<AgentSessionEntity> sessions =
        agentSessions.findByEnvironmentIdAndStatusInOrderByCreatedAtDesc(
            environmentId, List.of(AgentSessionStatus.COMPLETED));
    List<AgentSessionEntity> recent =
        sessions.stream()
            .filter(s -> s.getCreatedAt() != null && !s.getCreatedAt().isBefore(since))
            .toList();

    long total = recent.size();
    long success =
        recent.stream()
            .filter(s ->
                s.getOutcome() == AgentOutcome.RESOLVED_VERIFIED
                    || s.getOutcome() == AgentOutcome.NO_ACTION_NEEDED)
            .count();
    double successRate = total == 0 ? 0.0 : (double) success / total;

    var current = buildLevelInfo(currentLevel, total, successRate);
    var next = currentLevel >= 2 ? null : buildLevelInfo(currentLevel + 1, 0L, 0.0);

    boolean canUpgrade = currentLevel < 2;

    String criteria =
        currentLevel >= 2
            ? "Đã ở mức cao nhất"
            : "Bạn có thể chủ động nâng cấp mức tự chủ của Agent.";

    return new ConfigContracts.AutonomyProgressionResponse(
        current, next, canUpgrade, criteria, total, successRate);
  }

  @Override
  public ConfigContracts.AutonomyProgressionResponse updateAutonomyLevel(
      UUID environmentId, int level) {
    if (level < 0 || level > 2) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "Autonomy level must be 0, 1 or 2");
    }
    var cfg = getOrCreate(environmentId);
    cfg.setAutonomyLevel(level);
    cfg.touch(clock.now());
    repo.save(cfg);
    log.info("selfhealing_autonomy_updated env={} newLevel={}", environmentId, level);
    return getAutonomyProgression(environmentId);
  }

  private ConfigContracts.AutonomyLevelInfo buildLevelInfo(
      int level, long sessions, double successRate) {
    return switch (level) {
      case 0 ->
          new ConfigContracts.AutonomyLevelInfo(
              0,
              "Quan sát",
              "Agent chỉ phân tích và đưa ra đề xuất, KHÔNG thực thi bất kỳ action nào.",
              sessions,
              successRate);
      case 1 ->
          new ConfigContracts.AutonomyLevelInfo(
              1,
              "Đề xuất",
              "Agent tự chạy action LOW risk. MEDIUM/HIGH risk cần phê duyệt từ người vận hành.",
              sessions,
              successRate);
      case 2 ->
          new ConfigContracts.AutonomyLevelInfo(
              2,
              "Tự động có duyệt",
              "Agent tự chạy LOW risk và MEDIUM risk (khi có precedent). HIGH risk vẫn cần duyệt.",
              sessions,
              successRate);
      default ->
          new ConfigContracts.AutonomyLevelInfo(
              level, "Unknown", "Không xác định", sessions, successRate);
    };
  }

  @Override
  @Transactional(readOnly = true)
  public PolicyConfigResponse getPolicy(UUID environmentId) {
    return toPolicy(getOrCreate(environmentId));
  }

  @Override
  public PolicyConfigResponse updatePolicy(UUID environmentId, UpdatePolicyConfigRequest req) {
    if (req == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_REQUEST_REQUIRED");
    }
    SelfHealingEnvironmentConfigEntity e = getOrCreate(environmentId);
    Instant now = clock.now();

    if (req.autoApproveMinConfidence() != null) {
      double v = req.autoApproveMinConfidence();
      if (v < 0.0 || v > 1.0) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "SELF_HEALING_CONFIDENCE_OUT_OF_RANGE");
      }
      e.setAutoApproveMinConfidence(BigDecimal.valueOf(v).setScale(3, RoundingMode.HALF_UP));
    }
    if (req.autoApproveMaxBlastRadius() != null) {
      if (req.autoApproveMaxBlastRadius() < 1) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "SELF_HEALING_BLAST_RADIUS_MUST_BE_POSITIVE");
      }
      e.setAutoApproveMaxBlastRadius(req.autoApproveMaxBlastRadius());
    }
    if (req.maxAttemptsPerFailure() != null) {
      if (req.maxAttemptsPerFailure() < 1) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "SELF_HEALING_MAX_ATTEMPTS_MUST_BE_POSITIVE");
      }
      e.setMaxAttemptsPerFailure(req.maxAttemptsPerFailure());
    }
    if (req.verificationWindowSeconds() != null) {
      if (req.verificationWindowSeconds() < 10) {
        throw BusinessException.of(
            ErrorCode.VALIDATION_ERROR, "SELF_HEALING_VERIFY_WINDOW_TOO_SMALL");
      }
      e.setVerificationWindowSeconds(req.verificationWindowSeconds());
    }
    if (req.allowedActions() != null) {
      List<String> sanitized = new ArrayList<>();

      for (String action : req.allowedActions()) {
        if (action == null || action.isBlank()) {
          continue;
        }

        // Normalize action ID to lowercase
        String normalized = action.trim().toLowerCase(Locale.ROOT);

        // Keep only supported actions and remove duplicates
        if (VALID_ACTIONS.contains(normalized) && !sanitized.contains(normalized)) {
          sanitized.add(normalized);
        }
      }

      e.setAllowedActions(sanitized);
    }

    e.touch(now);
    SelfHealingEnvironmentConfigEntity saved = repo.save(e);
    log.info(
        "selfhealing_policy_updated env={} confidence={} blast={} actions={}",
        environmentId,
        saved.getAutoApproveMinConfidence(),
        saved.getAutoApproveMaxBlastRadius(),
        saved.getAllowedActions().size());
    return toPolicy(saved);
  }

  // ─────────────────────────────────────────────────────────────
  // Redaction
  // ─────────────────────────────────────────────────────────────

  @Override
  @Transactional(readOnly = true)
  public RedactionConfigResponse getRedaction(UUID environmentId) {
    return toRedaction(getOrCreate(environmentId));
  }

  @Override
  public RedactionConfigResponse updateRedaction(
      UUID environmentId, UpdateRedactionConfigRequest req) {
    if (req == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_REQUEST_REQUIRED");
    }
    SelfHealingEnvironmentConfigEntity e = getOrCreate(environmentId);
    Instant now = clock.now();

    if (req.enabled() != null) e.setRedactionEnabled(req.enabled());
    if (req.rules() != null) {
      List<Map<String, Object>> sanitized = new ArrayList<>();
      for (var r : req.rules()) {
        if (r == null) continue;
        String pattern = r.variablePattern() == null ? null : r.variablePattern().trim();
        if (pattern == null || pattern.isBlank()) continue;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(
            "id",
            r.id() == null || r.id().isBlank() ? UUID.randomUUID().toString() : r.id().trim());
        m.put("variablePattern", pattern);
        m.put("scope", r.scope() == null || r.scope().isBlank() ? "*" : r.scope().trim());
        sanitized.add(m);
      }
      e.setRedactionRules(sanitized);
    }

    e.touch(now);
    SelfHealingEnvironmentConfigEntity saved = repo.save(e);
    log.info(
        "selfhealing_redaction_updated env={} enabled={} ruleCount={}",
        environmentId,
        saved.isRedactionEnabled(),
        saved.getRedactionRules() == null ? 0 : saved.getRedactionRules().size());
    return toRedaction(saved);
  }

  // ─────────────────────────────────────────────────────────────
  // Feature flags
  // ─────────────────────────────────────────────────────────────

  @Override
  @Transactional(readOnly = true)
  public FeatureFlagResponse getFeatureFlag(UUID environmentId) {
    return toFlag(getOrCreate(environmentId));
  }

  @Override
  public FeatureFlagResponse updateFeatureFlag(UUID environmentId, UpdateFeatureFlagRequest req) {
    if (req == null) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SELF_HEALING_REQUEST_REQUIRED");
    }
    SelfHealingEnvironmentConfigEntity e = getOrCreate(environmentId);
    Instant now = clock.now();

    if (req.selfhealingEnabled() != null) {
      e.setSelfhealingEnabled(req.selfhealingEnabled());
    }
    if (req.aiEnabled() != null) {
      e.setAiEnabled(req.aiEnabled());
    }

    e.touch(now);
    SelfHealingEnvironmentConfigEntity saved = repo.save(e);
    log.info(
        "selfhealing_feature_flag_updated env={} selfhealing={} ai={}",
        environmentId,
        saved.isSelfhealingEnabled(),
        saved.isAiEnabled());
    return toFlag(saved);
  }

  // ─────────────────────────────────────────────────────────────
  // Mappers
  // ─────────────────────────────────────────────────────────────

  private static PolicyConfigResponse toPolicy(SelfHealingEnvironmentConfigEntity e) {
    return new PolicyConfigResponse(
        e.getAutoApproveMinConfidence() == null
            ? 0.8
            : e.getAutoApproveMinConfidence().doubleValue(),
        e.getAutoApproveMaxBlastRadius(),
        e.getMaxAttemptsPerFailure(),
        e.getVerificationWindowSeconds(),
        e.getAllowedActions() == null ? List.of() : e.getAllowedActions());
  }

  private static RedactionConfigResponse toRedaction(SelfHealingEnvironmentConfigEntity e) {
    List<RedactionConfigResponse.RedactionRuleDto> rules = new ArrayList<>();
    if (e.getRedactionRules() != null) {
      for (Map<String, Object> m : e.getRedactionRules()) {
        if (m == null) continue;
        rules.add(
            new RedactionConfigResponse.RedactionRuleDto(
                stringOrNull(m.get("id")),
                stringOrNull(m.get("variablePattern")),
                stringOrNull(m.get("scope"))));
      }
    }
    return new RedactionConfigResponse(e.isRedactionEnabled(), rules);
  }

  private static FeatureFlagResponse toFlag(SelfHealingEnvironmentConfigEntity e) {
    return new FeatureFlagResponse(e.isSelfhealingEnabled(), e.isAiEnabled());
  }

  private static String stringOrNull(Object v) {
    return v == null ? null : String.valueOf(v);
  }
}
