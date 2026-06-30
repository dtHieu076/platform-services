package com.workflow_platform.core.systemconfig;

import com.workflow_platform.core.systemconfig.dto.*;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
@Validated
@Tag(name = "System Configuration", description = "Endpoints for infrastructure tuning, configs exporting/restoring, and diagnostic logs proxying")
public class SystemConfigController {

    private final SystemConfigService systemConfigService;

    @PutMapping("/configs")
    @Operation(summary = "Update Configurations", description = "Modifies parameters belonging to security, email, engine, or system groups with auditing trail.")
    public ApiResponse<SystemConfigResponse> updateConfigs(@RequestBody @Valid UpdateSystemConfigsRequest request) {
        return ApiResponse.success(systemConfigService.updateConfigs(request));
    }

    @PostMapping("/configs/export")
    @Operation(summary = "Export System Configurations", description = "Compiles all system settings, environments metadata, and rules into an exported configuration bundle.")
    public ApiResponse<ExportConfigsResponse> exportConfigs() {
        return ApiResponse.success(systemConfigService.exportConfigs());
    }

    @PostMapping("/configs/restore")
    @Operation(summary = "Restore System Configurations", description = "Overwrites system configuration states using a previously exported settings bundle.")
    public ApiResponse<Void> restoreConfigs(@RequestBody @Valid RestoreConfigsRequest request) {
        systemConfigService.restoreConfigs(request);
        return ApiResponse.success(null);
    }

    @GetMapping("/logs")
    @Operation(summary = "Query System Diagnostic Logs", description = "Proxies diagnostic queries and returns indexed application/engine level console outputs.")
    public ApiResponse<List<SystemLogResponse>> queryLogs(
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(systemConfigService.queryLogs(level, module, from, to, search, page, pageSize));
    }
}