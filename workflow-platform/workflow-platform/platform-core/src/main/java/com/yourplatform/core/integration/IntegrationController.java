package com.yourplatform.core.integration;

import com.yourplatform.core.common.response.ApiResponse;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.integration.dto.CredentialResponse;
import com.yourplatform.core.integration.dto.HealthCheckResponse;
import com.yourplatform.core.integration.dto.IssueCredentialRequest;
import com.yourplatform.core.integration.dto.RegisterServiceRequest;
import com.yourplatform.core.integration.dto.ServiceDetailResponse;
import com.yourplatform.core.integration.dto.ServiceResponse;
import com.yourplatform.core.integration.dto.UpdateServiceRequest;
import com.yourplatform.core.integration.dto.UpdateTopicPermissionsRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * REST controller for Satellite Service (Integration) management.
 * Covers UC-33 -> UC-40 (registration, credentials, topic permissions,
 * connection status, detail/stats, communication channel & rate limit, health check).
 */
@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
@Tag(name = "Integration", description = "APIs for managing satellite services integrated with the platform")
public class IntegrationController {

    private final IntegrationService integrationService;

    @Operation(summary = "Register a new satellite service", description = "UC-33: register a new service allowed to integrate with the platform")
    @PostMapping
    public ResponseEntity<ApiResponse<ServiceResponse>> register(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RegisterServiceRequest request) {
        ServiceResponse response = integrationService.register(environment, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Issue a service credential", description = "UC-34: issue a new API key or OAuth2 client credential, shown only once")
    @PostMapping("/{id}/credentials")
    public ResponseEntity<ApiResponse<CredentialResponse>> issueCredential(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody IssueCredentialRequest request) {
        CredentialResponse response = integrationService.issueCredential(environment, id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Update topic permissions", description = "UC-35: replace the full set of topics a service is allowed to process")
    @PutMapping("/{id}/topic-permissions")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateTopicPermissions(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTopicPermissionsRequest request) {
        Map<String, Object> response = integrationService.updateTopicPermissions(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "List satellite services", description = "UC-36: list services with connection status (online/offline)")
    @GetMapping
    public ResponseEntity<PageResponse<ServiceResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID ownerTeamId) {
        PageResponse<ServiceResponse> response = integrationService.list(environment, page, pageSize, status, ownerTeamId);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get service detail and stats", description = "UC-37: performance statistics of a single satellite service")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(required = false) OffsetDateTime statsFrom,
            @RequestParam(required = false) OffsetDateTime statsTo) {
        ServiceDetailResponse response = integrationService.getById(environment, id, statsFrom, statsTo);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Update service configuration", description = "UC-38 / UC-40: update communication channel and rate/throughput limits")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ServiceResponse>> update(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateServiceRequest request) {
        ServiceResponse response = integrationService.update(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Health check a service", description = "UC-39: actively probe the communication channel to a satellite service")
    @PostMapping("/{id}/health-check")
    public ResponseEntity<ApiResponse<HealthCheckResponse>> healthCheck(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        HealthCheckResponse response = integrationService.healthCheck(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
