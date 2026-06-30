package com.workflow_platform.core.alert;

import com.workflow_platform.core.alert.dto.*;
import com.workflow_platform.core.job.dto.BackgroundJobResponse;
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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Validated
@Tag(name = "Monitoring & Alerts", description = "Endpoints for dashboard metrics, performance reports, and alert rules management")
public class AlertController {

    private final AlertService alertService;

    @GetMapping("/dashboard/overview")
    @Operation(summary = "Get Dashboard Overview", description = "Retrieves real-time counts of running instances, open incidents, active services, and system metrics.")
    public ApiResponse<DashboardOverviewResponse> getDashboardOverview() {
        return ApiResponse.success(alertService.getDashboardOverview());
    }

    @GetMapping("/reports/process-performance")
    @Operation(summary = "Get Process Performance Report", description = "Retrieves aggregated process performance data, including execution duration statistics and success rates over time.")
    public ApiResponse<List<ProcessPerformanceResponse>> getProcessPerformance(
            @RequestParam UUID processDefinitionId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "day") String granularity) {
        return ApiResponse.success(alertService.getProcessPerformance(processDefinitionId, from, to, granularity));
    }

    @GetMapping("/reports/service-performance")
    @Operation(summary = "Get Service Performance Report", description = "Retrieves performance comparison metrics among different satellite services.")
    public ApiResponse<List<ServicePerformanceResponse>> getServicePerformance(
            @RequestParam(required = false) List<UUID> serviceIds,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to) {
        return ApiResponse.success(alertService.getServicePerformance(serviceIds, from, to));
    }

    @PostMapping("/alert-rules")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create Alert Rule", description = "Creates a new automated alert rule based on specific system metrics.")
    public ApiResponse<AlertRuleResponse> createAlertRule(@RequestBody @Valid CreateAlertRuleRequest request) {
        return ApiResponse.success(alertService.createAlertRule(request));
    }

    @GetMapping("/alert-rules")
    @Operation(summary = "List Alert Rules", description = "Fetches all defined alert rules in the current environment.")
    public ApiResponse<List<AlertRuleResponse>> listAlertRules() {
        return ApiResponse.success(alertService.listAlertRules());
    }

    @PutMapping("/alert-rules/{id}")
    @Operation(summary = "Update Alert Rule", description = "Modifies an existing alert rule by its identifier.")
    public ApiResponse<AlertRuleResponse> updateAlertRule(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateAlertRuleRequest request) {
        return ApiResponse.success(alertService.updateAlertRule(id, request));
    }

    @DeleteMapping("/alert-rules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete Alert Rule", description = "Permanently deletes or soft-disables an alert rule by ID.")
    public ApiResponse<Void> deleteAlertRule(@PathVariable UUID id) {
        alertService.deleteAlertRule(id);
        return ApiResponse.success(null);
    }

    @PostMapping("/notification-channels")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create Notification Channel", description = "Registers a new alerting destination channel (Slack, Webhook, Email, etc.).")
    public ApiResponse<NotificationChannelResponse> createNotificationChannel(@RequestBody @Valid CreateNotificationChannelRequest request) {
        return ApiResponse.success(alertService.createNotificationChannel(request));
    }

    @GetMapping("/notification-channels")
    @Operation(summary = "List Notification Channels", description = "Retrieves all configured notification destination channels.")
    public ApiResponse<List<NotificationChannelResponse>> listNotificationChannels() {
        return ApiResponse.success(alertService.listNotificationChannels());
    }

    @PostMapping("/notification-channels/{id}/test")
    @Operation(summary = "Test Notification Channel", description = "Triggers a test alert to ensure the notification channel configuration is working correctly.")
    public ApiResponse<Object> testNotificationChannel(@PathVariable UUID id) {
        return ApiResponse.success(alertService.testNotificationChannel(id));
    }

    @PostMapping("/reports/export")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Export Historical Data Report", description = "Enqueues an asynchronous background job to compile and export instances, tasks, or incidents records to CSV/Excel.")
    public ApiResponse<BackgroundJobResponse> exportReport(@RequestBody @Valid ExportReportRequest request) {
        return ApiResponse.success(alertService.exportReport(request));
    }
}