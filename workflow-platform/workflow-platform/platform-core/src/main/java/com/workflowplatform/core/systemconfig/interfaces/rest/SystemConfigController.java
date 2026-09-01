package com.workflowplatform.core.systemconfig.interfaces.rest;

import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.systemconfig.application.port.in.ExportSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.RestoreSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.application.port.in.UpdateSystemConfigUseCase;
import com.workflowplatform.core.systemconfig.interfaces.rest.mapper.SystemConfigRestMapper;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.ExportConfigRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.RestoreConfigRequest;
import com.workflowplatform.core.systemconfig.interfaces.rest.request.UpdateSystemConfigRequest;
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
public class SystemConfigController {
    private final UpdateSystemConfigUseCase update;
    private final ExportSystemConfigUseCase export;
    private final RestoreSystemConfigUseCase restore;
    private final SystemConfigRestMapper mapper;

    public SystemConfigController(UpdateSystemConfigUseCase update, ExportSystemConfigUseCase export, RestoreSystemConfigUseCase restore, SystemConfigRestMapper mapper) {
        this.update = update;
        this.export = export;
        this.restore = restore;
        this.mapper = mapper;
    }

    @PutMapping
    public ResponseEntity<?> update(@RequestHeader("X-Environment") String environment, @RequestBody UpdateSystemConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(update.execute(mapper.toCommand(environment, request)))));
    }

    @GetMapping("/export")
    public ResponseEntity<?> export(@RequestHeader("X-Environment") String environment, ExportConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(export.execute(mapper.toQuery(environment, request)))));
    }

    @PostMapping("/restore")
    public ResponseEntity<?> restore(@RequestHeader("X-Environment") String environment, @RequestBody RestoreConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.success(restore.execute(mapper.toCommand(environment, request))));
    }
}
