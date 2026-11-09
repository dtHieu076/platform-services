package com.workflowplatform.core.integration;

import com.workflowplatform.core.integration.dto.MetricsContracts.ListServiceMetricsRequest;
import com.workflowplatform.core.integration.dto.MetricsContracts.ServiceMetricsRangeResponse;
import com.workflowplatform.core.integration.dto.MetricsContracts.ServiceMetricsResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.CredentialCreatedResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.GenerateServiceCredentialRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.ListRecentFailuresRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.ListServicesRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.LookupServicesRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.RecentFailureItemResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.RegisterServiceRequest;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceAvailabilityResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceCredentialResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceDetailResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceHealthCheckResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceListItemResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceLiveStatsResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceLookupResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServicePageResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.ServiceResponse;
import com.workflowplatform.core.integration.dto.ServiceContracts.UpdateServiceRequest;
import com.workflowplatform.core.integration.entity.enums.MetricsGranularity;
import com.workflowplatform.core.integration.service.ServiceCredentialService;
import com.workflowplatform.core.integration.service.ServiceManagementService;
import com.workflowplatform.core.integration.service.ServiceMetricsService;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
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

    private final ServiceManagementService managementService;
    private final ServiceCredentialService credentialService;
    private final ServiceMetricsService metricsService;
    private final EnvironmentResolver environmentResolver;
    private final ActorContextPort actorContext;

    // ============================================================
    // REGISTER / LIST / DETAIL / LOOKUP / AVAILABILITY
    // ============================================================

    @PostMapping
    public ResponseEntity<ApiResponse<ServiceResponse>> register(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RegisterServiceRequest request,
            HttpServletRequest httpServletRequest) {

        ActorPrincipal actor = requirePlatformAdmin();
        UUID environmentId = environmentResolver.resolve(environment);

        ServiceResponse response = managementService.register(
                environmentId,
                request,
                actor.id(),
                resolveClientIp(httpServletRequest),
                resolveUserAgent(httpServletRequest));

        return ResponseEntity.created(URI.create("/api/v1/services/" + response.id()))
                .body(ApiResponse.success(response));
    }

    @GetMapping("/availability")
    public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkAvailability(
            @RequestHeader("X-Environment") String environment,
            @RequestParam("serviceId") String serviceId) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(managementService.checkAvailability(environmentId, serviceId)));
    }

    @GetMapping("/check-name")
    public ResponseEntity<ApiResponse<ServiceAvailabilityResponse>> checkName(
            @RequestHeader("X-Environment") String environment, @RequestParam("name") String name) {
        if (name == null || name.isBlank()) {
            return ResponseEntity.ok(ApiResponse.success(ServiceAvailabilityResponse.alreadyExists("")));
        }
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(managementService.checkAvailability(environmentId, name)));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ServiceListItemResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @ModelAttribute ListServicesRequest request) {
        UUID environmentId = environmentResolver.resolve(environment);
        ServicePageResponse page = managementService.list(environmentId, request);
        return ResponseEntity.ok(PageResponse.of(page.items(), page.page(), page.pageSize(), page.totalItems()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> get(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(managementService.detail(environmentId, id)));
    }

    @GetMapping("/{id}/live-stats")
    public ResponseEntity<ApiResponse<ServiceLiveStatsResponse>> liveStats(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(managementService.liveStats(environmentId, id)));
    }

    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<List<ServiceLookupResponse>>> lookup(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(
                ApiResponse.success(managementService.lookup(environmentId, new LookupServicesRequest(search, limit))));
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
        return ResponseEntity.ok(ApiResponse.success(managementService.update(environmentId, id, request, actor.id())));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> activate(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(managementService.activate(environmentId, id, null, actor.id())));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> deactivate(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity
                .ok(ApiResponse.success(managementService.deactivate(environmentId, id, null, actor.id())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        ActorPrincipal actor = actorContext.requireCurrentActor();
        UUID environmentId = environmentResolver.resolve(environment);
        managementService.delete(environmentId, id, null, actor.id());
        return ResponseEntity.noContent().build();
    }

    // ============================================================
    // RECENT FAILURES / METRICS
    // ============================================================

    @GetMapping("/{id}/recent-failures")
    public ResponseEntity<ApiResponse<List<RecentFailureItemResponse>>> recentFailures(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "24") int hours,
            @RequestParam(defaultValue = "20") int limit) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(
                ApiResponse.success(
                        managementService.recentFailures(environmentId, id,
                                new ListRecentFailuresRequest(hours, limit))));
    }

    @GetMapping("/{id}/metrics")
    public ResponseEntity<ApiResponse<List<ServiceMetricsResponse>>> metrics(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "7") int days) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(ApiResponse.success(metricsService.list(environmentId, id, days)));
    }

    @GetMapping("/{id}/metrics/range")
    public ResponseEntity<ApiResponse<ServiceMetricsRangeResponse>> metricsRange(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam Instant from,
            @RequestParam Instant to,
            @RequestParam(required = false) String granularity,
            @RequestParam(required = false) Boolean comparePrevious) {
        UUID environmentId = environmentResolver.resolve(environment);
        ListServiceMetricsRequest request = new ListServiceMetricsRequest(
                from, to, granularity == null ? null : MetricsGranularity.from(granularity), comparePrevious);
        return ResponseEntity.ok(ApiResponse.success(metricsService.listRange(environmentId, id, request)));
    }

    // ============================================================
    // CREDENTIALS (path /api/v1/services/{id}/credentials)
    // ============================================================

    @GetMapping("/{id}/credentials")
    public ResponseEntity<List<ServiceCredentialResponse>> listCredentials(
            @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(credentialService.list(environmentId, id));
    }

    @PostMapping("/{id}/credentials")
    public ResponseEntity<ApiResponse<CredentialCreatedResponse>> generateCredential(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody GenerateServiceCredentialRequest request) {
        ActorPrincipal actor = requirePlatformAdmin();
        UUID environmentId = environmentResolver.resolve(environment);
        CredentialCreatedResponse view = credentialService.generate(environmentId, id, request, actor.id());
        return ResponseEntity.created(URI.create("/api/v1/services/" + id + "/credentials/" + view.credentialId()))
                .body(ApiResponse.success(view));
    }

    // ============================================================
    // HEALTH CHECKS (path /api/v1/services/{id}/health-checks)
    // ============================================================

    @GetMapping("/{id}/health-checks")
    public ResponseEntity<List<ServiceHealthCheckResponse>> listHealthChecks(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "20") int limit) {
        UUID environmentId = environmentResolver.resolve(environment);
        return ResponseEntity.ok(managementService.listHealthChecks(environmentId, id, limit));
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private ActorPrincipal requirePlatformAdmin() {
        ActorPrincipal actor = actorContext
                .findCurrentActor()
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.UNAUTHENTICATED,
                                "Yêu cầu đăng nhập để thực hiện thao tác"));
        if (!actor.isPlatformAdmin()) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED, "Chỉ Platform Admin có quyền đăng ký Service vệ tinh");
        }
        return actor;
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null)
            return "unknown";
        return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
                .filter(ip -> !ip.isBlank())
                .map(ip -> ip.split(",")[0].trim())
                .orElseGet(() -> Optional.ofNullable(request.getRemoteAddr()).orElse("unknown"));
    }

    private String resolveUserAgent(HttpServletRequest request) {
        if (request == null)
            return "unknown";
        return Optional.ofNullable(request.getHeader("User-Agent"))
                .filter(ua -> !ua.isBlank())
                .orElse("unknown");
    }
}