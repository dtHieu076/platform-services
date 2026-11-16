package com.workflowplatform.core.selfhealing.agents.performance.watch;

import com.workflowplatform.core.selfhealing.agents.performance.config.PerformanceWatchProperties;
import com.workflowplatform.core.selfhealing.agents.performance.correlation.CorrelationStrategy;
import com.workflowplatform.core.selfhealing.agents.performance.detector.PerformanceDetectorStrategy;
import com.workflowplatform.core.selfhealing.agents.performance.prompt.PerformanceInsightNarrator;
import com.workflowplatform.core.selfhealing.agents.performance.source.ChangeEventReader;
import com.workflowplatform.core.selfhealing.agents.performance.source.PerformanceSignalReader;
import com.workflowplatform.core.selfhealing.domain.performance.entity.PerformanceInsightEntity;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import com.workflowplatform.core.selfhealing.domain.performance.vo.CorrelatedChange;
import com.workflowplatform.core.selfhealing.domain.performance.vo.SignalSnapshot;
import com.workflowplatform.core.selfhealing.integration.notification.NotificationPort;
import com.workflowplatform.core.selfhealing.repository.PerformanceInsightRepository;
import com.workflowplatform.core.selfhealing.service.SelfHealingEnvironmentConfigService;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PerformanceAnomalyWatchService {
  private static final Logger log = LoggerFactory.getLogger(PerformanceAnomalyWatchService.class);
  private final PerformanceSignalReader signalReader;
  private final ChangeEventReader changeEventReader;
  private final PerformanceDetectorStrategy detector;
  private final CorrelationStrategy correlationStrategy;
  private final PerformanceInsightNarrator narrator;
  private final PerformanceInsightRepository insightRepository;
  private final PerformanceWatchProperties properties;
  private final MonitoredElementQueryPort monitoredElementQueryPort;
  private final PerformanceWatchRunRecorder runRecorder;
  private final NotificationPort notifications;
  private final SelfHealingEnvironmentConfigService envConfigService;
  private final ClockPort clock;

  public PerformanceAnomalyWatchService(
      PerformanceSignalReader signalReader,
      ChangeEventReader changeEventReader,
      @Qualifier("multiSignalDetector") PerformanceDetectorStrategy detector,
      @Qualifier("topologyWeightedCorrelation") CorrelationStrategy correlationStrategy,
      PerformanceInsightNarrator narrator,
      PerformanceInsightRepository insightRepository,
      PerformanceWatchProperties properties,
      MonitoredElementQueryPort monitoredElementQueryPort,
      PerformanceWatchRunRecorder runRecorder,
      NotificationPort notifications,
      SelfHealingEnvironmentConfigService envConfigService,
      ClockPort clock) {
    this.signalReader = signalReader;
    this.changeEventReader = changeEventReader;
    this.detector = detector;
    this.correlationStrategy = correlationStrategy;
    this.narrator = narrator;
    this.insightRepository = insightRepository;
    this.properties = properties;
    this.monitoredElementQueryPort = monitoredElementQueryPort;
    this.runRecorder = runRecorder;
    this.notifications = notifications;
    this.envConfigService = envConfigService;
    this.clock = clock;
  }

  @Transactional
  public void runWatchCycle() {
    UUID runId = runRecorder.start();
    int scanned = 0;
    int created = 0;
    int failed = 0;
    try {
      Instant windowEnd = Instant.now();
      Instant windowStart = windowEnd.minus(properties.getWatchWindow());
      Instant baselineEnd = windowStart;
      Instant baselineStart = baselineEnd.minus(properties.getBaselineLookback());
      List<MonitoredElement> elements =
          monitoredElementQueryPort.listActiveElementsWithBaseline(
              properties.getBaselineMinSamples());
      scanned = elements.size();
      for (MonitoredElement element : elements) {
        try {
          boolean insightCreated =
              processElement(element, windowStart, windowEnd, baselineStart, baselineEnd);
          if (insightCreated) created++;
        } catch (RuntimeException ex) {
          failed++;
          log.error(
              "performance_watch_failed element={} error={}",
              element.elementId(),
              ex.getMessage(),
              ex);
        }
      }
      runRecorder.complete(runId, scanned, created, failed);
      log.info(
          "performance_watch_cycle_complete scanned={} created={} failed={}",
          scanned,
          created,
          failed);
    } catch (RuntimeException ex) {
      runRecorder.fail(runId, ex.getMessage());
      throw ex;
    }
  }

  private boolean processElement(
      MonitoredElement element,
      Instant windowStart,
      Instant windowEnd,
      Instant baselineStart,
      Instant baselineEnd) {
    Map<SignalSnapshot.Signal, Double> current =
        signalReader.readCurrent(
            element.processDefinitionId(),
            element.elementId(),
            element.jobType(),
            windowStart,
            windowEnd);
    Map<SignalSnapshot.Signal, Double> means =
        signalReader.readBaselineMean(
            element.processDefinitionId(),
            element.elementId(),
            element.jobType(),
            baselineStart,
            baselineEnd);
    Map<SignalSnapshot.Signal, Double> stds =
        signalReader.readBaselineStd(
            element.processDefinitionId(),
            element.elementId(),
            element.jobType(),
            baselineStart,
            baselineEnd);
    if (current.size() < 2 || means.isEmpty() || stds.isEmpty()) {
      return tryTrendInsight(element, windowStart, windowEnd);
    }
    SignalSnapshot snapshot =
        detector.evaluate(
            current,
            means,
            stds,
            new EnumMap<>(properties.getSignalWeights()),
            windowStart,
            windowEnd);
    if (!snapshot.isCoherent()) {
      return tryTrendInsight(element, windowStart, windowEnd);
    }
    Instant changePoint =
        windowStart.plusMillis(Duration.between(windowStart, windowEnd).toMillis() / 2);
    List<ChangeEventReader.ChangeEventView> candidates =
        changeEventReader.readForElement(
            element.environmentId(),
            element.elementId(),
            element.processKey(),
            changePoint,
            properties.getCorrelationWindow());
    List<CorrelatedChange> correlated =
        correlationStrategy.correlate(
            element.elementId(), element.processKey(), changePoint, candidates);
    Optional<PerformanceInsightEntity> maybe =
        PerformanceInsightEntity.createIfJustified(
            element.environmentId(),
            element.providerConfigId(),
            element.elementId(),
            element.processKey(),
            snapshot,
            correlated,
            properties.getMinCorrelationScore());
    if (maybe.isEmpty()) return false;
    PerformanceInsightEntity candidate = maybe.get();
    Optional<PerformanceInsightEntity> existing =
        insightRepository.findByDedupKeyAndStatusIn(
            candidate.getDedupKey(),
            List.of(PerformanceInsightStatus.NEW, PerformanceInsightStatus.ACKNOWLEDGED));
    if (existing.isPresent()) {
      PerformanceInsightEntity entity = existing.get();
      entity.refreshSignal(snapshot);
      insightRepository.save(entity);
      return false;
    }
    candidate.attachNarrative(narrator.writeNarrative(candidate));
    insightRepository.save(candidate);
    log.info(
        "performance_insight_created element={} diagnosis={}",
        element.elementId(),
        candidate.getDiagnosisType());
    dispatchNotification(element, candidate);
    return true;
  }

  private boolean tryTrendInsight(
      MonitoredElement element, Instant windowStart, Instant windowEnd) {
    if (!properties.isTrendDetectionEnabled()) return false;
    try {
      int days = properties.getTrendWindowDays();
      Instant currentStart = windowEnd.minus(Duration.ofDays(days));
      Instant prevEnd = currentStart;
      Instant prevStart = prevEnd.minus(Duration.ofDays(days));
      Map<SignalSnapshot.Signal, Double> currentWeek =
          signalReader.readWindow(
              element.processDefinitionId(),
              element.elementId(),
              element.jobType(),
              currentStart,
              windowEnd);
      Map<SignalSnapshot.Signal, Double> prevWeek =
          signalReader.readWindow(
              element.processDefinitionId(),
              element.elementId(),
              element.jobType(),
              prevStart,
              prevEnd);
      Double curP95 = currentWeek.get(SignalSnapshot.Signal.LATENCY_P95);
      Double oldP95 = prevWeek.get(SignalSnapshot.Signal.LATENCY_P95);
      if (curP95 == null || oldP95 == null || oldP95 <= 0.0) return false;
      double pctChange = (curP95 - oldP95) / oldP95 * 100.0;
      if (pctChange < properties.getTrendThresholdPct()) return false;
      // Dedupe: chưa có trend insight mở cho element trong 24h
      String dedupKey =
          "trend:"
              + element.elementId()
              + ":"
              + windowEnd.atZone(ZoneOffset.UTC).toLocalDate().toString();
      Optional<PerformanceInsightEntity> existing =
          insightRepository.findByDedupKeyAndStatusIn(
              dedupKey,
              List.of(PerformanceInsightStatus.NEW, PerformanceInsightStatus.ACKNOWLEDGED));
      if (existing.isPresent()) return false;
      // Build snapshot từ prevWeek as baseline để có signal breakdown
      Map<SignalSnapshot.Signal, Double> means =
          signalReader.readBaselineMean(
              element.processDefinitionId(),
              element.elementId(),
              element.jobType(),
              prevStart,
              prevEnd);
      Map<SignalSnapshot.Signal, Double> stds =
          signalReader.readBaselineStd(
              element.processDefinitionId(),
              element.elementId(),
              element.jobType(),
              prevStart,
              prevEnd);
      SignalSnapshot snapshot;
      if (means.isEmpty() || stds.isEmpty()) {
        // Không đủ để build snapshot — tạo empty snapshot với current + pctChange info
        snapshot =
            new SignalSnapshot(
                currentWeek,
                new EnumMap<>(SignalSnapshot.Signal.class),
                new EnumMap<>(properties.getSignalWeights()),
                currentStart,
                windowEnd,
                2,
                4.0);
      } else {
        snapshot =
            detector.evaluate(
                currentWeek,
                means,
                stds,
                new EnumMap<>(properties.getSignalWeights()),
                currentStart,
                windowEnd);
      }
      // Correlation lookup cho changes gần đây
      Instant changePoint = windowEnd.minus(Duration.ofDays(1));
      List<ChangeEventReader.ChangeEventView> candidates =
          changeEventReader.readForElement(
              element.environmentId(),
              element.elementId(),
              element.processKey(),
              changePoint,
              Duration.ofDays(days));
      List<CorrelatedChange> correlated =
          correlationStrategy.correlate(
              element.elementId(), element.processKey(), changePoint, candidates);
      PerformanceInsightEntity insight =
          PerformanceInsightEntity.createTrendJustified(
              element.environmentId(),
              element.providerConfigId(),
              element.elementId(),
              element.processKey(),
              snapshot,
              pctChange,
              correlated);
      insight.attachNarrative(
          String.format(
              "Latency p95 của '%s' tăng %.1f%% trong %d ngày qua (từ %.0fms lên %.0fms). " + "%s",
              element.elementId(),
              pctChange,
              days,
              oldP95,
              curP95,
              correlated.isEmpty()
                  ? "Không phát hiện change event tương quan — có thể do tăng traffic hoặc tài"
                      + " nguyên."
                  : "Tương quan với " + correlated.size() + " change event."));
      insightRepository.save(insight);
      log.info(
          "performance_insight_trend_created element={} pctChange={}",
          element.elementId(),
          pctChange);
      return true;
    } catch (RuntimeException ex) {
      log.debug("trend_insight_failed element={} error={}", element.elementId(), ex.getMessage());
      return false;
    }
  }

  private void dispatchNotification(MonitoredElement element, PerformanceInsightEntity insight) {
    try {
      var alertConfig = envConfigService.getPerformanceAlertConfig(element.environmentId());
      if (alertConfig == null || !alertConfig.enabled()) {
        log.debug(
            "performance_insight_notify_skipped insightId={} reason=disabled", insight.getId());
        return;
      }
      Map<String, Object> payload = buildNotificationPayload(element, insight);
      notifications.dispatch(
          element.environmentId(), "selfhealing.performance.insight.created", payload);
    } catch (RuntimeException exception) {
      log.warn(
          "performance_insight_notify_failed insightId={} environmentId={} error={}",
          insight.getId(),
          element.environmentId(),
          exception.getMessage());
    }
  }

  private Map<String, Object> buildNotificationPayload(
      MonitoredElement element, PerformanceInsightEntity insight) {
    Map<String, Object> payload = new LinkedHashMap<>();
    putIfNotNull(payload, "eventId", insight.getId());
    putIfNotNull(payload, "insightId", insight.getId());
    putIfNotNull(payload, "processDefinitionId", element.processDefinitionId());
    putIfNotNull(payload, "providerConfigId", element.providerConfigId());
    putIfNotBlank(payload, "elementId", insight.getElementId());
    putIfNotBlank(payload, "processKey", insight.getProcessKey());
    putIfNotBlank(payload, "jobType", element.jobType());
    putIfNotNull(payload, "diagnosisType", insight.getDiagnosisType());
    putIfNotNull(payload, "suggestedActionType", insight.getSuggestedActionType());
    putIfNotNull(payload, "status", insight.getStatus());
    putIfNotNull(payload, "createdAt", insight.getCreatedAt());
    payload.put("correlationKey", insight.getId().toString());
    return Map.copyOf(payload);
  }

  private void putIfNotNull(Map<String, Object> target, String key, Object value) {
    if (value == null) {
      return;
    }
    if (value instanceof UUID uuid) {
      target.put(key, uuid.toString());
      return;
    }
    if (value instanceof Enum<?> enumValue) {
      target.put(key, enumValue.name());
      return;
    }
    if (value instanceof Instant instant) {
      target.put(key, instant.toString());
      return;
    }
    target.put(key, value);
  }

  private void putIfNotBlank(Map<String, Object> target, String key, String value) {
    if (value == null || value.isBlank()) {
      return;
    }
    target.put(key, value.trim());
  }

  public interface MonitoredElementQueryPort {
    List<MonitoredElement> listActiveElementsWithBaseline(int minBuckets);
  }

  public record MonitoredElement(
      UUID environmentId,
      UUID providerConfigId,
      UUID processDefinitionId,
      String elementId,
      String jobType,
      String processKey) {}
}
