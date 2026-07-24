package com.workflowplatform.core.alert;

import com.workflowplatform.core.alert.dto.AlertRuleResponse;
import com.workflowplatform.core.alert.dto.CreateAlertRuleRequest;
import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for Alert Rule management (UC-56).
 */
@RestController
@RequestMapping("/api/v1/alert-rules")
@RequiredArgsConstructor
@Tag(name = "Alert Rule", description = "APIs for configuring threshold-based alert rules")
public class AlertRuleController {

    private final AlertRuleService alertRuleService;

    @Operation(summary = "Create an alert rule", description = "UC-56: define a condition that triggers an automatic alert")
    @PostMapping
    public ResponseEntity<ApiResponse<AlertRuleResponse>> create(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody CreateAlertRuleRequest request) {
        AlertRuleResponse response = alertRuleService.create(environment, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List alert rules", description = "UC-56: list configured alert rules")
    @GetMapping
    public ResponseEntity<PageResponse<AlertRuleResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        PageResponse<AlertRuleResponse> response = alertRuleService.list(environment, page, pageSize);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Update an alert rule", description = "UC-56: update the condition or notification channel of an existing rule")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AlertRuleResponse>> update(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody CreateAlertRuleRequest request) {
        AlertRuleResponse response = alertRuleService.update(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Delete an alert rule", description = "UC-56: remove an alert rule")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        alertRuleService.delete(environment, id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}