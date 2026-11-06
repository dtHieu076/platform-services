package com.workflowplatform.core.selfhealing.pipeline.recording;

import com.workflowplatform.core.selfhealing.config.SelfHealingProperties;
import com.workflowplatform.core.selfhealing.domain.entity.AgentSessionEntity;
import com.workflowplatform.core.selfhealing.domain.entity.ErrorCatalogEntryEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.enums.AgentOutcome;
import com.workflowplatform.core.selfhealing.domain.enums.FailureSeverity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.repository.AgentSessionRepository;
import com.workflowplatform.core.selfhealing.repository.ErrorCatalogEntryRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Đọc catalogSuggestion từ báo cáo agent (agent_sessions.report_json),
 * tạo ErrorCatalogEntryEntity SOURCE_AI với suggestionStatus = PENDING.
 * Không phụ thuộc failure.diagnosis nữa.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogSuggestionWorker {

    private final FailureRepository failures;
    private final AgentSessionRepository sessions;
    private final ErrorCatalogEntryRepository catalogRepo;
    private final SelfHealingProperties properties;
    private final ClockPort clock;

    private final Set<UUID> processed = ConcurrentHashMap.newKeySet();

    @Scheduled(fixedDelayString = "${platform.selfhealing.suggestion.poll-interval-ms:120000}")
    public void runOnce() {
        if (properties.suggestion() != null
                && Boolean.FALSE.equals(properties.suggestion().enabled())) {
            return;
        }

        int hours = properties.suggestion() == null || properties.suggestion().lookbackHours() == null
                ? 24
                : properties.suggestion().lookbackHours();
        Instant since = clock.now().minus(Duration.ofHours(hours));

        List<FailureEntity> resolved = failures.findByStatusInOrderByDetectedAtAsc(
                List.of(FailureStatus.RESOLVED), PageRequest.of(0, 50));
        if (resolved.isEmpty())
            return;

        List<FailureEntity> relevant = resolved.stream()
                .filter(f -> f.getResolvedAt() != null && !f.getResolvedAt().isBefore(since))
                .filter(f -> !processed.contains(f.getId()))
                .collect(Collectors.toList());

        int created = 0;
        for (FailureEntity f : relevant) {
            try {
                suggestFrom(f).ifPresent(id -> processed.add(f.getId()));
                created++;
            } catch (RuntimeException ex) {
                log.warn("suggestion_worker_item_failed failureId={} error={}", f.getId(), ex.getMessage());
            }
        }
        if (!relevant.isEmpty()) {
            log.info("catalog_suggestion_cycle candidates={} processed={}", relevant.size(), created);
        }
    }

    @Transactional
    protected Optional<UUID> suggestFrom(FailureEntity failure) {
        AgentSessionEntity session = sessions
                .findFirstByFailureIdAndStatusInOrderByCreatedAtDesc(
                        failure.getId(), List.of(com.workflowplatform.core.selfhealing.domain.enums.AgentSessionStatus.COMPLETED))
                .filter(s -> s.getOutcome() == AgentOutcome.RESOLVED_VERIFIED)
                .filter(s -> s.getReportJson() != null)
                .orElse(null);
        if (session == null)
            return Optional.empty();

        Object raw = session.getReportJson().get("catalogSuggestion");
        if (!(raw instanceof Map<?, ?>)) return Optional.empty();

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> s = (Map<String, Object>) raw;

            String code = String.valueOf(s.getOrDefault("code", "")).trim();
            if (code.isEmpty()) return Optional.empty();

            boolean exists = catalogRepo
                    .findByEnvironmentIdAndEnabledTrueOrderBySeverityDesc(failure.getEnvironmentId())
                    .stream()
                    .anyMatch(e -> e.getCode().equalsIgnoreCase(code)
                            && Objects.equals(e.getScopeProcessDefinitionId(), failure.getProcessDefinitionId())
                            && Objects.equals(e.getScopeJobType(), failure.getJobType()));
            if (exists) return Optional.empty();

            Map<String, Object> matchCond = s.get("matchConditions") instanceof Map<?, ?>
                    ? castMap(s.get("matchConditions"))
                    : Map.of("errorCodeEquals",
                            failure.getErrorCode() == null ? "" : failure.getErrorCode());

            Map<String, Object> playbook = s.get("playbook") instanceof Map<?, ?>
                    ? castMap(s.get("playbook"))
                    : Map.of();

            ErrorCatalogEntryEntity entity = ErrorCatalogEntryEntity.create(
                    failure.getEnvironmentId(),
                    code,
                    failure.getProcessDefinitionId(),
                    failure.getJobType(),
                    matchCond,
                    String.valueOf(s.getOrDefault("businessMeaning", failure.getNormalizedMessage())),
                    null,
                    parseSeverity(String.valueOf(s.getOrDefault("severity", "MEDIUM"))),
                    null,
                    String.valueOf(s.getOrDefault("handlingPlan", "")),
                    playbook,
                    ErrorCatalogEntryEntity.SOURCE_AI,
                    clock.now());
            return Optional.of(catalogRepo.save(entity).getId());

        } catch (RuntimeException ex) {
            log.warn("catalog_suggestion_failed error={}", ex.getMessage());
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Object o) {
        return (Map<String, Object>) o;
    }

    private static FailureSeverity parseSeverity(String raw) {
        try {
            return FailureSeverity.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (RuntimeException e) {
            return FailureSeverity.MEDIUM;
        }
    }
}