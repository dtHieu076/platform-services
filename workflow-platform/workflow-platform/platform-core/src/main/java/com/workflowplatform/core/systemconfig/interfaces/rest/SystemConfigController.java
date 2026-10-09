package com.workflowplatform.core.systemconfig.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.systemconfig.application.port.in.ExportSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.RestoreSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.UpdateSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigExportResult;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigRestoreResult;
import com.workflowplatform.core.systemconfig.application.result.SystemConfigUpdateResult;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.SystemConfigRestMapper;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.ExportConfigRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.RestoreConfigRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.UpdateSystemConfigRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system-configs")
@RequiredArgsConstructor
public class SystemConfigController {

  private final UpdateSystemConfigUseCase update;
  private final ExportSystemConfigUseCase export;
  private final RestoreSystemConfigUseCase restore;
  private final SystemConfigRestMapper mapper;

  @PutMapping
  public ResponseEntity<ApiResponse<SystemConfigUpdateResult>> update(
      @RequestHeader("X-Environment") String environment,
      @RequestBody UpdateSystemConfigRequest request) {
    SystemConfigUpdateResult result = update.execute(mapper.toCommand(environment, request));
    return ResponseEntity.ok(ApiResponse.success(result));
  }

  @GetMapping("/export")
  public ResponseEntity<ApiResponse<SystemConfigExportResult>> export(
      @RequestHeader("X-Environment") String environment, ExportConfigRequest request) {
    SystemConfigExportResult result = export.execute(mapper.toQuery(environment, request));
    return ResponseEntity.ok(ApiResponse.success(result));
  }

  @PostMapping("/restore")
  public ResponseEntity<ApiResponse<SystemConfigRestoreResult>> restore(
      @RequestHeader("X-Environment") String environment,
      @RequestBody RestoreConfigRequest request) {
    SystemConfigRestoreResult result = restore.execute(mapper.toCommand(environment, request));
    return ResponseEntity.ok(ApiResponse.success(result));
  }
}
