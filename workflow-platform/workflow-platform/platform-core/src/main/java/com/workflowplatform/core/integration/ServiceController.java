package com.workflowplatform.core.integration;

import com.workflowplatform.core.integration.dto.request.ListRecentFailuresRequest;
import com.workflowplatform.core.integration.dto.request.ListServiceMetricsRequest;
import com.workflowplatform.core.integration.dto.request.ListServicesRequest;
import com.workflowplatform.core.integration.dto.request.LookupServicesRequest;
import com.workflowplatform.core.integration.dto.request.RegisterServiceRequest;
import com.workflowplatform.core.integration.dto.request.UpdateServiceRequest;
import com.workflowplatform.core.integration.dto.response.RecentFailureItemResponse;
import com.workflowplatform.core.integration.dto.response.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.dto.response.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.response.ServiceListItemResponse;
import com.workflowplatform.core.integration.dto.response.ServiceLiveStatsResponse;
import com.workflowplatform.core.integration.dto.response.ServiceLookupResponse;
import com.workflowplatform.core.integration.dto.response.ServiceMetricsRangeResponse;
import com.workflowplatform.core.integration.dto.response.ServiceMetricsResponse;
import com.workflowplatform.core.integration.dto.response.ServicePageResponse;
import com.workflowplatform.core.integration.dto.response.ServiceResponse;
import com.workflowplatform.core.integration.entity.enums.MetricsGranularity;
import com.workflowplatform.core.integration.service.ServiceCommandService;
import com.workflowplatform.core.integration.service.ServiceMetricsService;
import com.workflowplatform.core.integration.service.ServiceQueryService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
public class ServiceController {

  private final ServiceCommandService commandService;
  private final ServiceQueryService queryService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;
  private final ServiceMetricsService metricsService;

  // ============================================================
  // REGISTER
  // ============================================================

  @PostMapping
  public ResponseEntity<ApiResponse<ServiceResponse>> register(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody RegisterServiceRequest request,
      HttpServletRequest httpServletRequest) {

    ActorPrincipal actor = requirePlatformAdmin();
    UUID environmentId = environmentResolver.resolve(environment);

    ServiceResponse response =
        commandService.register(
            environmentId,
            request,
            actor.id(),
            resolveClientIp(httpServletRequest),
            resolveUserAgent(httpServletRequest));

    return ResponseEntity.created(URI.create("/api/v1/services/" + response.id()))
        .body(ApiResponse.success(response));
  }

  // ============================================================
  // AVAILABILITY / CHECK-NAME
  // ============================================================

  @GetMapping("/availability")
  public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkAvailability(
      @RequestHeader("X-Environment") String environment,
      @RequestParam("serviceId") String serviceId) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(queryService.checkAvailability(environmentId, serviceId)));
  }

  @GetMapping("/check-name")
  public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkName(
      @RequestHeader("X-Environment") String environment, @RequestParam("name") String name) {

    if (name == null || name.isBlank()) {
      return ResponseEntity.ok(ApiResponse.success(ServiceAvailabilityResponse.alreadyExists("")));
    }

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(queryService.checkAvailability(environmentId, name)));
  }

  // ============================================================
  // LIST / GET / LOOKUP
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<ServiceListItemResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @ModelAttribute ListServicesRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ServicePageResponse page = queryService.list(environmentId, request);

    return ResponseEntity.ok(
        PageResponse.of(page.items(), page.page(), page.pageSize(), page.totalItems()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ServiceDetailResponse>> get(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(queryService.detail(environmentId, id)));
  }

  @Operation(
      summary = "Get service live stats",
      description =
          "Real-time snapshot: worker in-flight, per-topic throughput, pending count, 24h summary."
              + " FE dùng để vẽ map realtime ở tab Vận hành.")
  @GetMapping("/{id}/live-stats")
  public ResponseEntity<ApiResponse<ServiceLiveStatsResponse>> liveStats(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(queryService.liveStats(environmentId, id)));
  }

  @GetMapping("/lookup")
  public ResponseEntity<ApiResponse<List<ServiceLookupResponse>>> lookup(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "20") int limit) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(
        ApiResponse.success(
            queryService.lookup(environmentId, new LookupServicesRequest(search, limit))));
  }

  // ============================================================
  // UPDATE / ACTIVATE / DEACTIVATE / DELETE
  // ============================================================

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<ServiceDetailResponse>> update(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateServiceRequest request) {

    ActorPrincipal actor = actorContext.requireCurrentActor();
    UUID environmentId = environmentResolver.resolve(environment);

    return ResponseEntity.ok(
        ApiResponse.success(commandService.update(environmentId, id, request, actor.id())));
  }

  @PostMapping("/{id}/activate")
  public ResponseEntity<ApiResponse<ServiceDetailResponse>> activate(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = actorContext.requireCurrentActor();
    UUID environmentId = environmentResolver.resolve(environment);

    return ResponseEntity.ok(
        ApiResponse.success(commandService.activate(environmentId, id, null, actor.id())));
  }

  @PostMapping("/{id}/deactivate")
  public ResponseEntity<ApiResponse<ServiceDetailResponse>> deactivate(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = actorContext.requireCurrentActor();
    UUID environmentId = environmentResolver.resolve(environment);

    return ResponseEntity.ok(
        ApiResponse.success(commandService.deactivate(environmentId, id, null, actor.id())));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    ActorPrincipal actor = actorContext.requireCurrentActor();
    UUID environmentId = environmentResolver.resolve(environment);

    commandService.delete(environmentId, id, null, actor.id());
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/{id}/recent-failures")
  public ResponseEntity<ApiResponse<List<RecentFailureItemResponse>>> recentFailures(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(defaultValue = "24") int hours,
      @RequestParam(defaultValue = "20") int limit) {

    UUID environmentId = environmentResolver.resolve(environment);
    ListRecentFailuresRequest request = new ListRecentFailuresRequest(hours, limit);
    return ResponseEntity.ok(
        ApiResponse.success(queryService.recentFailures(environmentId, id, request)));
  }

  @GetMapping("/{id}/metrics")
  public ResponseEntity<ApiResponse<List<ServiceMetricsResponse>>> metrics(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam(defaultValue = "7") int days) {

    UUID environmentId = environmentResolver.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(metricsService.list(environmentId, id, days)));
  }

  @Operation(
      summary = "Get service metrics by time range",
      description =
          "Returns daily/hourly/weekly/monthly aggregated metrics for a range."
              + " Auto-detects granularity if not specified."
              + " Supports comparison with the previous period of equal length.")
  @GetMapping("/{id}/metrics/range")
  public ResponseEntity<ApiResponse<ServiceMetricsRangeResponse>> metricsRange(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestParam Instant from,
      @RequestParam Instant to,
      @RequestParam(required = false) String granularity,
      @RequestParam(required = false) Boolean comparePrevious) {

    UUID environmentId = environmentResolver.resolve(environment);

    ListServiceMetricsRequest request =
        new ListServiceMetricsRequest(
            from,
            to,
            granularity == null ? null : MetricsGranularity.from(granularity),
            comparePrevious);

    return ResponseEntity.ok(
        ApiResponse.success(metricsService.listRange(environmentId, id, request)));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private ActorPrincipal requirePlatformAdmin() {
    ActorPrincipal actor =
        actorContext
            .findCurrentActor()
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.UNAUTHENTICATED, "Yêu cầu đăng nhập để thực hiện thao tác"));

    if (!actor.isPlatformAdmin()) {
      throw BusinessException.of(
          ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin có quyền đăng ký Service vệ tinh");
    }
    return actor;
  }

  private String resolveClientIp(HttpServletRequest request) {
    if (request == null) {
      return "unknown";
    }
    return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
        .filter(ip -> !ip.isBlank())
        .map(ip -> ip.split(",")[0].trim())
        .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
  }

  private String resolveUserAgent(HttpServletRequest request) {
    if (request == null) {
      return "unknown";
    }
    return Optional.ofNullable(request.getHeader("User-Agent"))
        .filter(ua -> !ua.isBlank())
        .orElse("unknown");
  }
}
