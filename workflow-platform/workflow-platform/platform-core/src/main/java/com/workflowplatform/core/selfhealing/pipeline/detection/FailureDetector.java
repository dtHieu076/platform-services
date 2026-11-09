package com.workflowplatform.core.selfhealing.pipeline.detection;

import com.workflowplatform.core.selfhealing.domain.entity.FailureEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureInstanceEntity;
import com.workflowplatform.core.selfhealing.domain.entity.FailureTransitionEntity;
import com.workflowplatform.core.selfhealing.domain.enums.FailureStatus;
import com.workflowplatform.core.selfhealing.domain.enums.FailureType;
import com.workflowplatform.core.selfhealing.domain.vo.DetectionSignal;
import com.workflowplatform.core.selfhealing.repository.FailureInstanceRepository;
import com.workflowplatform.core.selfhealing.repository.FailureRepository;
import com.workflowplatform.core.selfhealing.repository.FailureTransitionRepository;
import com.workflowplatform.core.shared.port.CachePort;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.systemconfig.entity.EnvironmentEntity;
import com.workflowplatform.core.systemconfig.repository.EnvironmentRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Service
@RequiredArgsConstructor
public class FailureDetector {

    private static final List<FailureStatus> ACTIVE_STATUSES = List.of(
            FailureStatus.DETECTED, FailureStatus.INVESTIGATING,
            FailureStatus.AWAITING_APPROVAL, FailureStatus.REMEDIATING,
            FailureStatus.VERIFYING, FailureStatus.ESCALATED);
    private static final int MAX_NORMALIZED_LENGTH = 500;
    private static final Pattern UUID_PATTERN = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern ISO_TIMESTAMP_PATTERN = Pattern.compile(
            "\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2})?");
    private static final Pattern UNIX_TS_PATTERN = Pattern.compile("\\b1[6-9]\\d{11}\\b");
    private static final Pattern ABSOLUTE_PATH_PATTERN = Pattern.compile("(/[\\w.\\-]+){3,}");
    private static final Pattern LONG_NUMBER_PATTERN = Pattern.compile("\\b\\d{4,}\\b");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s+");

    private final List<SignalDetector> detectors;
    private final FailureRepository failures;
    private final FailureInstanceRepository instances;
    private final FailureTransitionRepository transitions;
    private final TransactionTemplate txTemplate;
    private final CachePort cache;
    private final ClockPort clock;
    private final EnvironmentRepository environments;

    @Value("${platform.selfhealing.detection.lookback-minutes:30}")
    private int lookbackMinutes;

    @Scheduled(fixedDelayString = "${platform.selfhealing.detection.poll-interval-ms:60000}")
    public void runOnce() {
        var envs = environments.findAll();
        log.info("selfhealing_detection_start now={} envCount={} envIds={}",
                clock.now(),
                envs.size(),
                envs.stream().map(e -> e.getId().toString()).toList());
        for (EnvironmentEntity env : envs) {
            try {
                Instant since = resolveSince(env.getId(), FailureType.JOB_FAILED, clock.now());
                log.info("selfhealing_detection_env env={} since={}", env.getId(), since);
                detectFor(env.getId());
            } catch (RuntimeException ex) {
                log.warn("selfhealing_detection_env_failed env={} error={}", env.getId(), ex.getMessage(), ex);
            }
        }
        log.info("selfhealing_detection_end");
    }

    private void detectFor(UUID envId) {
        Instant now = clock.now();

        // Duyệt từng detector (JobFailed / Incident / Stuck / WorkerSilent)
        for (SignalDetector detector : detectors) {
            try {
                Instant since = resolveSince(envId, detector.type(), now);

                // 1. Mỗi detector quét từ mốc thời gian riêng lấy danh sách tín hiệu;
                // rỗng thì giữ mốc và sang detector kế tiếp
                List<DetectionSignal> signals = detector.detect(envId, since);
                if (signals.isEmpty()) {
                    updateWatermark(envId, detector.type(), since);
                    continue;
                }

                // 2. Ghi DB từng signal: fingerprint → gộp/tạo failure
                for (DetectionSignal signal : signals) {
                    try {
                        groupSignal(signal, fingerprint(signal), now);
                    } catch (RuntimeException ex) {
                        log.warn(
                                "selfhealing_group_signal_failed env={} type={} error={}",
                                envId,
                                detector.type(),
                                ex.getMessage());
                    }
                }

                // 3. Cập nhật watermark = max (không lùi)
                Instant max = signals.stream()
                        .map(DetectionSignal::occurredAt)
                        .filter(Objects::nonNull)
                        .max(Instant::compareTo)
                        .orElse(since);
                updateWatermark(envId, detector.type(), max.isAfter(since) ? max : since);
            } catch (RuntimeException ex) {
                // 4. Lỗi 1 detector → bỏ qua, detector khác chạy tiếp
                log.warn(
                        "selfhealing_detector_failed env={} type={} error={}",
                        envId,
                        detector.type(),
                        ex.getMessage(),
                        ex);
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Grouping — gộp signal vào failure theo fingerprint.
    // Cửa ngõ từ pipeline detection xuống DB
    // ─────────────────────────────────────────────────────────────
    // Đoạn mới
    private void groupSignal(DetectionSignal signal, String fp, Instant now) {
        txTemplate.executeWithoutResult(status -> {
            // (a) tìm theo fingerprint
            Optional<FailureEntity> byFp = failures.findFirstByFingerprintAndStatusInOrderByDetectedAtDesc(fp,
                    ACTIVE_STATUSES);

            // (b) nếu không có, tìm theo (env, instance, element) bất kể type
            Optional<FailureEntity> byInstance = signal.processInstanceId() == null
                    ? Optional.empty()
                    : failures.findActiveByInstanceAndElement(
                            signal.environmentId(), signal.processInstanceId(),
                            signal.elementId(), ACTIVE_STATUSES)
                            .stream().findFirst();

            FailureEntity failure;
            if (byFp.isPresent()) {
                failure = byFp.get();
            } else if (byInstance.isPresent()) {
                failure = byInstance.get();
            } else {
                failure = failures.save(FailureEntity.createNew(
                        signal.environmentId(), fp, signal.type(), signal.severity(),
                        signal.processDefinitionId(), signal.processDefinitionVersion(),
                        signal.elementId(), signal.jobType(), signal.errorCode(),
                        signal.rawErrorMessage(), null, null, null, now));
                transitions.save(FailureTransitionEntity.create(
                        failure.getId(), null, FailureStatus.DETECTED,
                        "auto-detected " + signal.type(), null, "SYSTEM", now));
            }

            if (failure.getStatus() == FailureStatus.ESCALATED) {
                failure.reopen(now);
                failures.save(failure);
                transitions.save(FailureTransitionEntity.create(
                        failure.getId(),
                        FailureStatus.ESCALATED,
                        FailureStatus.DETECTED,
                        "new signal for escalated failure -> re-triage",
                        null,
                        "SYSTEM",
                        now));
                log.info("selfhealing_failure_reopened failureId={} fingerprint={} reason=new_signal", failure.getId(),
                        fp);
            }

            if (signal.processInstanceId() != null) {
                failure.addAffectedInstance(signal.processInstanceId());
                failures.save(failure);
                instances.findByFailureIdAndProcessInstanceId(failure.getId(), signal.processInstanceId())
                        .orElseGet(() -> instances.save(FailureInstanceEntity.create(
                                failure.getId(), signal.processInstanceId(),
                                signal.evidenceSummary(), now)));
            } else {
                failures.save(failure);
            }
        });
    }

    // ─────────────────────────────────────────────────────────────
    // Fingerprint — ghép định danh lỗi rồi băm SHA-256
    // ─────────────────────────────────────────────────────────────

    private static String fingerprint(DetectionSignal s) {
        StringBuilder sb = new StringBuilder(128);
        sb.append(s.environmentId()).append('|');
        sb.append(s.type()).append('|');
        sb.append(nullSafe(s.elementId())).append('|');
        sb.append(nullSafe(s.jobType())).append('|');
        sb.append(nullSafe(s.processDefinitionId())).append('|');
        sb.append(nullSafe(s.processDefinitionVersion())).append('|');
        sb.append(nullSafe(s.normalizedErrorClass())).append('|');
        sb.append(normalizeMessage(s.rawErrorMessage()));
        return sha256Hex(sb.toString());
    }

    /* Thay phần biến động (UUID, timestamp, path, số dài) bằng placeholder, gộp whitespace, cắt 500. */
    private static String normalizeMessage(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank())
            return "";
        String s = rawMessage;
        s = UUID_PATTERN.matcher(s).replaceAll("<UUID>");
        s = ISO_TIMESTAMP_PATTERN.matcher(s).replaceAll("<TS>");
        s = UNIX_TS_PATTERN.matcher(s).replaceAll("<TS>");
        s = ABSOLUTE_PATH_PATTERN.matcher(s).replaceAll("<PATH>");
        s = LONG_NUMBER_PATTERN.matcher(s).replaceAll("<N>");
        s = WHITESPACE_PATTERN.matcher(s).replaceAll(" ").trim();
        return s.length() > MAX_NORMALIZED_LENGTH ? s.substring(0, MAX_NORMALIZED_LENGTH) : s;
    }

    private static String nullSafe(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private static String sha256Hex(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("FINGERPRINT_HASH_FAILED", e);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // Watermark — mốc quét incremental theo (env, detector type)
    // ─────────────────────────────────────────────────────────────

    private Instant resolveSince(UUID envId, FailureType type, Instant now) {
        return cache.get(watermarkKey(envId, type), String.class)
                .map(Instant::parse)
                .map(t -> t.minus(Duration.ofMinutes(5)))
                .orElseGet(() -> now.minusSeconds((long) lookbackMinutes * 60L));
    }

    private void updateWatermark(UUID envId, FailureType type, Instant watermark) {
        cache.put(watermarkKey(envId, type), watermark.toString(), Duration.ofHours(24));
    }

    private static String watermarkKey(UUID envId, FailureType type) {
        return "selfhealing:watermark:" + envId + ":" + type;
    }
}
