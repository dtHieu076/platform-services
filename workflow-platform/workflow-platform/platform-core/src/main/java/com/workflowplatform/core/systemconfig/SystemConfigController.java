package com.workflowplatform.core.systemconfig;

import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.ExportSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.RestoreSystemConfigRequest;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemConfigExportResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemConfigRestoreResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.SystemConfigUpdateResponse;
import com.workflowplatform.core.systemconfig.dto.SystemConfigContracts.UpdateSystemConfigRequest;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import com.workflowplatform.core.systemconfig.service.SystemConfigService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/system-configs")
@RequiredArgsConstructor
public class SystemConfigController {

  private final SystemConfigService configService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  @PutMapping
  public ResponseEntity<ApiResponse<SystemConfigUpdateResponse>> update(
      @RequestHeader("X-Environment") String environment,
      @Valid @RequestBody UpdateSystemConfigRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = actorContext.requireCurrentActor().id();

    return ResponseEntity.ok(
        ApiResponse.success(configService.update(environmentId, request, actorId)));
  }

  @GetMapping("/export")
  public ResponseEntity<ApiResponse<SystemConfigExportResponse>> export(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(required = false) Boolean includeSecrets) {

    UUID environmentId = environmentResolver.resolve(environment);
    var request = new ExportSystemConfigRequest(includeSecrets);

    return ResponseEntity.ok(ApiResponse.success(configService.export(environmentId, request)));
  }

  @PostMapping("/restore")
  public ResponseEntity<ApiResponse<SystemConfigRestoreResponse>> restore(
      @RequestHeader("X-Environment") String environment,
      @RequestBody RestoreSystemConfigRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = actorContext.requireCurrentActor().id();

    return ResponseEntity.ok(
        ApiResponse.success(configService.restore(environmentId, request, actorId)));
  }
}
