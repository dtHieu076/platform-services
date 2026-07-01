package com.yourplatform.core.processdefinition;

import com.yourplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.yourplatform.core.common.response.ApiResponse;
import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.processdefinition.dto.ArchiveProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.ChangeOwnerRequest;
import com.yourplatform.core.processdefinition.dto.DeployProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.MigrateProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.ProcessDefinitionDetailResponse;
import com.yourplatform.core.processdefinition.dto.ProcessDefinitionListItemResponse;
import com.yourplatform.core.processdefinition.dto.ProcessDefinitionResponse;
import com.yourplatform.core.processdefinition.dto.SuspendProcessDefinitionRequest;
import com.yourplatform.core.processdefinition.dto.UpdateMetadataRequest;
import com.yourplatform.core.processdefinition.dto.ValidateBpmnResponse;
import com.yourplatform.core.processdefinition.dto.VersionDiffResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for Process Definition management.
 * Covers UC-01 -> UC-12 (deploy, list, detail, suspend/activate/archive,
 * ownership, version diff, migration, validation and metadata).
 */
@RestController
@RequestMapping("/api/v1/process-definitions")
@RequiredArgsConstructor
@Tag(name = "Process Definition", description = "APIs for managing BPMN process definitions on Zeebe")
public class ProcessDefinitionController {

    private final ProcessDefinitionService processDefinitionService;

    @Operation(summary = "Deploy a new BPMN file", description = "UC-01 / UC-04: deploy a new process or a new version of an existing process")
    @PostMapping(value = "/deploy", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> deploy(
            @RequestHeader("X-Environment") String environment,
            @RequestPart("file") MultipartFile file,
            @Valid @ModelAttribute DeployProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.deploy(environment, file, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List process definitions", description = "UC-02: list process definitions with pagination, search and filters")
    @GetMapping
    public ResponseEntity<PageResponse<ProcessDefinitionListItemResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID teamId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PageResponse<ProcessDefinitionListItemResponse> response = processDefinitionService.list(
                environment, page, pageSize, status, teamId, search, tags, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get process definition detail", description = "UC-03: view diagram, versions and instance statistics of a process definition")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") Boolean includeBpmn,
            @RequestParam(defaultValue = "false") Boolean includeVersions) {
        ProcessDefinitionDetailResponse response = processDefinitionService.getById(environment, id, includeBpmn, includeVersions);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Suspend process definition", description = "UC-05: block new instance creation at platform level (no Zeebe call)")
    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> suspend(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody(required = false) SuspendProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.suspend(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Activate process definition", description = "UC-06: reactivate a suspended process definition")
    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> activate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id) {
        ProcessDefinitionResponse response = processDefinitionService.activate(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Archive process definition", description = "UC-07: soft-delete a process definition that is no longer used")
    @PostMapping("/{id}/archive")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> archive(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody ArchiveProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.archive(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Change process definition owner", description = "UC-08: assign an owning team to a process definition")
    @PutMapping("/{id}/owner")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> changeOwner(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody ChangeOwnerRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.changeOwner(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Diff two BPMN versions", description = "UC-09: compare added/removed/modified elements between two versions")
    @GetMapping("/{id}/versions/diff")
    public ResponseEntity<ApiResponse<VersionDiffResponse>> diffVersions(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @RequestParam Integer fromVersion,
            @RequestParam Integer toVersion) {
        VersionDiffResponse response = processDefinitionService.diffVersions(environment, id, fromVersion, toVersion);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Migrate running instances", description = "UC-10: migrate running instances of an old version to a target version (async)")
    @PostMapping("/{id}/migrate")
    public ResponseEntity<ApiResponse<BackgroundJobResponse>> migrate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody MigrateProcessDefinitionRequest request) {
        BackgroundJobResponse response = processDefinitionService.migrate(environment, id, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Validate BPMN file", description = "UC-11: dry-run validation of a BPMN file before deployment, no data is persisted")
    @PostMapping(value = "/validate", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<ValidateBpmnResponse>> validate(
            @RequestHeader("X-Environment") String environment,
            @RequestPart("file") MultipartFile file) {
        ValidateBpmnResponse response = processDefinitionService.validate(environment, file);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Update process definition metadata", description = "UC-12: update description and tags of a process definition")
    @PutMapping("/{id}/metadata")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> updateMetadata(
            @RequestHeader("X-Environment") String environment,
            @PathVariable UUID id,
            @Valid @org.springframework.web.bind.annotation.RequestBody UpdateMetadataRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.updateMetadata(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
