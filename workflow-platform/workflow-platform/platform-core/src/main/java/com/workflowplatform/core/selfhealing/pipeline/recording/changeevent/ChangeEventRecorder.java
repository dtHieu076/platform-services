package com.workflowplatform.core.selfhealing.pipeline.recording.changeevent;

import com.workflowplatform.core.auditlog.entity.AuditLogEntity;
import com.workflowplatform.core.auditlog.repository.AuditLogRepository;
import com.workflowplatform.core.selfhealing.domain.entity.ChangeEventEntity;
import com.workflowplatform.core.selfhealing.domain.enums.ChangeEventType;
import com.workflowplatform.core.selfhealing.repository.ChangeEventRepository;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeEventRecorder {

    private static final String WATERMARK_PREFIX = "selfhealing:change_event:watermark:";
    private static final Duration LOOKBACK = Duration.ofMinutes(15);

    private final AuditLogRepository auditLogs;
    private final ChangeEventRepository changeEvents;
    private final EnvironmentRepository environments;
    private final CachePort cache;
    private final ClockPort clock;

    @Value("${platform.selfhealing.recorder.change.poll-interval-ms:30000}")
    private long pollIntervalMs;

    @Scheduled(fixedDelayString = "${platform.selfhealing.recorder.change.poll-interval-ms:30000}")
    public void poll() {
        // Watermark GLOBAL (audit_logs không có env) — dùng chung, sau đó fan-out theo env
        Instant now = clock.now();
        Instant since = cache.get("selfhealing:change_event:global_watermark", String.class)
                .map(Instant::parse)
                .orElseGet(() -> now.minus(LOOKBACK));

        Specification<AuditLogEntity> spec = (root, cq, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            ps.add(cb.greaterThan(root.get("createdAt"), since));
            ps.add(root.get("action").in(
                    "process.deploy", "config.update",
                    "service.credential_generate", "webhook.rotate_secret"));
            return cb.and(ps.toArray(new Predicate[0]));
        };

        List<AuditLogEntity> rows = auditLogs.findAll(spec);
        Instant max = since;

        for (AuditLogEntity r : rows) {
            try {
                ChangeEventType type = mapAction(r.getAction());
                if (type == null)
                    continue;
                // Resource ID của audit là UUID; nếu target là process instance thì join env,
                // nếu target là process definition thì dùng env mặc định.
                UUID envId = resolveEnvForAudit(r);
                var entity = ChangeEventEntity.create(
                        type,
                        r.getResourceId() == null ? "unknown" : r.getResourceId(),
                        r.getResourceType(),
                        r.getActorUserId(),
                        buildDiff(r, envId),
                        r.getCreatedAt() == null ? now : r.getCreatedAt());
                entity.setEnvironmentId(envId);
                changeEvents.save(entity);
                if (r.getCreatedAt() != null && r.getCreatedAt().isAfter(max)) {
                    max = r.getCreatedAt();
                }
            } catch (RuntimeException ex) {
                log.warn("change_event_persist_failed id={} error={}", r.getId(), ex.getMessage());
            }
        }
        cache.put("selfhealing:change_event:global_watermark", max.toString(), Duration.ofHours(24));
    }

    private UUID resolveEnvForAudit(AuditLogEntity r) {
        // Nếu audit có metadata chứa environmentId → dùng
        // Else return null (thay vì throw)
        return null;
    }

    private Map<String, Object> buildDiff(AuditLogEntity r, UUID envId) {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("action", r.getAction());
        if (envId != null)
            d.put("environmentId", envId.toString());
        return d;
    }

    private ChangeEventType mapAction(String action) {
        if (action == null)
            return null;
        return switch (action.toLowerCase(Locale.ROOT)) {
            case "process.deploy" -> ChangeEventType.PROCESS_DEPLOYED;
            case "config.update" -> ChangeEventType.CONFIG_CHANGED;
            case "service.credential_generate", "webhook.rotate_secret" ->
                ChangeEventType.SECRET_ROTATED;
            default -> null;
        };
    }
}