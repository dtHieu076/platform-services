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
import java.time.Duration;
import java.time.Instant;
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
      SelfHealingEnvironmentConfigService envConfigService) {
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

    if (current.size() < 2 || means.isEmpty() || stds.isEmpty()) return false;

    SignalSnapshot snapshot =
        detector.evaluate(
            current,
            means,
            stds,
            new EnumMap<>(properties.getSignalWeights()),
            windowStart,
            windowEnd);
    if (!snapshot.isCoherent()) return false;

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

  private void dispatchNotification(MonitoredElement element, PerformanceInsightEntity insight) {
    try {
      var alertConfig = envConfigService.getPerformanceAlertConfig(element.environmentId());
      if (alertConfig == null || !alertConfig.enabled()) {
        log.debug(
            "performance_insight_notify_skipped insightId={} reason=disabled", insight.getId());
        return;
      }
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("insightId", insight.getId().toString());
      payload.put("elementId", insight.getElementId());
      payload.put("processKey", insight.getProcessKey());
      payload.put("diagnosisType", String.valueOf(insight.getDiagnosisType()));
      payload.put("suggestedActionType", insight.getSuggestedActionType());
      payload.put("createdAt", String.valueOf(insight.getCreatedAt()));
      notifications.dispatch(element.environmentId(), "performance.insight.created", payload);
    } catch (RuntimeException ex) {
      log.debug(
          "performance_insight_notify_failed insightId={} error={}",
          insight.getId(),
          ex.getMessage());
    }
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
