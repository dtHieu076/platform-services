package com.workflow_platform.core.service;

import com.workflow_platform.core.service.dto.*;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/services")
@RequiredArgsConstructor
@Validated
@Tag(name = "Satellite Services", description = "Endpoints for registering external workers, managing OAuth credentials, and polling performance logs")
public class ServiceController {

    private final ServiceService serviceService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register Satellite Service", description = "Registers a new microservice that processes specific external task queues.")
    public ApiResponse<ServiceResponse> registerService(@RequestBody @Valid RegisterServiceRequest request) {
        return ApiResponse.success(serviceService.registerService(request));
    }

    @PostMapping("/{id}/credentials")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Issue Service Credentials", description = "Generates strong API Key/OAuth client secrets. Note: Secrets are only displayed once upon generation.")
    public ApiResponse<CredentialResponse> issueCredentials(
            @PathVariable UUID id,
            @RequestBody @Valid IssueCredentialRequest request) {
        return ApiResponse.success(serviceService.issueCredentials(id, request));
    }

    @PutMapping("/{id}/topic-permissions")
    @Operation(summary = "Update Topic Permissions", description = "Updates the authorization list of topics that a registered service is permitted to fetch.")
    public ApiResponse<Object> updateTopicPermissions(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateTopicPermissionsRequest request) {
        return ApiResponse.success(serviceService.updateTopicPermissions(id, request));
    }

    @GetMapping
    @Operation(summary = "List Registered Services", description = "Lists registered satellite services and their connection status.")
    public ApiResponse<List<ServiceResponse>> listServices(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String connectionStatus,
            @RequestParam(required = false) String search) {
        return ApiResponse.success(serviceService.listServices(status, connectionStatus, search));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Service Details", description = "Returns deep monitoring, execution throughput, and error metrics of a service.")
    public ApiResponse<ServiceDetailsResponse> getServiceDetails(@PathVariable UUID id) {
        return ApiResponse.success(serviceService.getServiceDetails(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update Service Configuration", description = "Modifies a service's rate limiting parameters or toggles its messaging transport mode.")
    public ApiResponse<ServiceResponse> updateServiceConfig(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateServiceConfigRequest request) {
        return ApiResponse.success(serviceService.updateServiceConfig(id, request));
    }

    @PostMapping("/{id}/health-check")
    @Operation(summary = "Execute Connection Probe", description = "Forces a real-time connection check probe towards the service and reports latency metrics.")
    public ApiResponse<ServiceHealthCheckResponse> healthCheck(@PathVariable UUID id) {
        return ApiResponse.success(serviceService.healthCheck(id));
    }
}