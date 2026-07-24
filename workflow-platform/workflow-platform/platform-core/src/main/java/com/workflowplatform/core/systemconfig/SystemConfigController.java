package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.systemconfig.dto.ExportConfigRequest;
import com.workflowplatform.core.systemconfig.dto.ExportConfigResponse;
import com.workflowplatform.core.systemconfig.dto.RestoreConfigRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigResponse;
import com.workflowplatform.core.systemconfig.dto.UpdateSystemConfigRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * REST controller for System Configuration management.
 * Covers UC-41 (infrastructure), UC-42 (engine), UC-43 (security),
 * UC-45 (export/backup) and UC-46 (restore).
 */
@RestController
@RequestMapping("/api/v1/system/configs")
@RequiredArgsConstructor
@Tag(name = "System Config", description = "APIs for managing infrastructure/engine/security configuration via AdminUI")
public class SystemConfigController {

    private final SystemConfigService systemConfigService;

    @Operation(summary = "Update system configuration", description = "UC-41 / UC-42 / UC-43: update whitelisted config keys, optionally testing the Zeebe Gateway connection first")
    @PutMapping
    public ResponseEntity<ApiResponse<SystemConfigResponse>> update(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody UpdateSystemConfigRequest request) {
        SystemConfigResponse response = systemConfigService.update(environment, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Export system configuration", description = "UC-45: export all configuration as a backup file, secrets masked unless include_secrets=true")
    @PostMapping("/export")
    public ResponseEntity<ApiResponse<ExportConfigResponse>> export(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody(required = false) ExportConfigRequest request) {
        ExportConfigResponse response = systemConfigService.export(environment, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Restore system configuration", description = "UC-46: restore configuration from a backup file, supports dry-run preview")
    @PostMapping("/restore")
    public ResponseEntity<ApiResponse<Map<String, Object>>> restore(
            @RequestHeader("X-Environment") String environment,
            @Valid @RequestBody RestoreConfigRequest request) {
        Map<String, Object> response = systemConfigService.restore(environment, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
    }
}
