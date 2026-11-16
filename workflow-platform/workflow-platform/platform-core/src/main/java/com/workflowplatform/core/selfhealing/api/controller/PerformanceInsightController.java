package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.PerformanceWatchContracts;
import com.workflowplatform.core.selfhealing.api.dto.response.PerformanceInsightResponse;
import com.workflowplatform.core.selfhealing.domain.performance.enums.DiagnosisType;
import com.workflowplatform.core.selfhealing.domain.performance.enums.PerformanceInsightStatus;
import com.workflowplatform.core.selfhealing.service.PerformanceInsightQueryService;
import com.workflowplatform.core.selfhealing.service.PerformanceWatchQueryService;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/selfhealing/performance/insights")
public class PerformanceInsightController {

  private final PerformanceInsightQueryService queryService;
  private final EnvironmentResolver environments;
  private final PerformanceWatchQueryService watchQuery;

  @GetMapping
  public ResponseEntity<PageResponse<PerformanceInsightResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) PerformanceInsightStatus status,
      @RequestParam(required = false) String elementId,
      @RequestParam(required = false) String processKey,
      @RequestParam(required = false) DiagnosisType diagnosisType,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant to,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize) {
    UUID envId = environments.resolve(environment);
    var filter =
        new PerformanceInsightQueryService.Filter(
            envId, status, elementId, processKey, diagnosisType, from, to);
    var result = queryService.list(filter, page, pageSize);
    return ResponseEntity.ok(
        PageResponse.of(result.items(), result.page(), result.pageSize(), result.totalItems()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<PerformanceInsightResponse>> get(@PathVariable UUID id) {
    return queryService
        .get(id)
        .map(r -> ResponseEntity.ok(ApiResponse.success(r)))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  @PostMapping("/{id}/feedback")
  public ResponseEntity<Void> feedback(
      @PathVariable UUID id, @RequestParam PerformanceInsightQueryService.Feedback feedback) {
    boolean applied = queryService.applyFeedback(id, feedback);
    return applied ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
  }

  @GetMapping("/watchlist")
  public ResponseEntity<ApiResponse<PerformanceWatchContracts.WatchlistResponse>> watchlist(
      @RequestHeader("X-Environment") String environment) {
    UUID envId = environments.resolve(environment);
    var elements = watchQuery.listWatchElements(envId);
    var response =
        new PerformanceWatchContracts.WatchlistResponse(
            elements.stream()
                .map(e ->
                    new PerformanceWatchContracts.WatchElementResponse(
                        e.processDefinitionId(),
                        e.processKey(),
                        e.processName(),
                        e.elementId(),
                        e.elementName(),
                        e.jobType(),
                        e.status().name(),
                        e.bucketCount(),
                        e.learningSince(),
                        e.lastBucketAt(),
                        e.currentInsightId(),
                        e.lastInsightAt(),
                        e.hoursToReady(),
                        e.bucketsToReady()))
                .toList());
    return ResponseEntity.ok(ApiResponse.success(response));
  }

  @GetMapping("/health")
  public ResponseEntity<ApiResponse<PerformanceWatchContracts.HealthResponse>> health(
      @RequestHeader("X-Environment") String environment) {
    UUID envId = environments.resolve(environment);
    var h = watchQuery.health(envId);
    return ResponseEntity.ok(
        ApiResponse.success(
            new PerformanceWatchContracts.HealthResponse(
                h.lastRunAt(),
                h.nextRunAt(),
                h.status().name(),
                h.totalElementsTracked(),
                h.totalElementsReady(),
                h.totalElementsLearning(),
                h.totalElementsStale(),
                h.activeAnomalies(),
                h.lastRunElementsScanned(),
                h.lastRunInsightsCreated(),
                h.lastRunElementsFailed(),
                h.lastRunError())));
  }
}
