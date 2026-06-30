package com.workflow_platform.core.processdefinition;

import com.workflow_platform.core.processdefinition.dto.*;
import com.workflow_platform.core.job.dto.BackgroundJobResponse;
import com.workflow_platform.core.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/process-definitions")
@RequiredArgsConstructor
@Validated
@Tag(name = "Process Definitions", description = "Endpoints for BPMN deployment, lifecycle control, versioning, and migration")
public class ProcessDefinitionController {

    private final ProcessDefinitionService processDefinitionService;

    @PostMapping(value = "/deploy", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Deploy BPMN File", description = "Uploads a new BPMN workflow model and registers it on both Platform DB and Camunda Engine.")
    public ApiResponse<ProcessDefinitionResponse> deploy(
            @RequestPart("file") MultipartFile file,
            @RequestPart("data") @Valid DeployProcessRequest request) {
        return ApiResponse.success(processDefinitionService.deploy(file, request));
    }

    @GetMapping
    @Operation(summary = "List Process Definitions", description = "Retrieves all workflow definitions visible in the context of the user scope.")
    public ApiResponse<List<ProcessDefinitionResponse>> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID teamId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) List<String> tags,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.success(processDefinitionService.list(status, teamId, search, tags, sortBy, sortDir, page, pageSize));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get Definition Details", description = "Returns complete definition metadata, historical versions, and statistics of a process definition.")
    public ApiResponse<ProcessDefinitionResponse> getById(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean includeBpmn,
            @RequestParam(defaultValue = "false") boolean includeVersions) {
        return ApiResponse.success(processDefinitionService.getById(id, includeBpmn, includeVersions));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend Process Definition", description = "Temporarily halts a workflow definition. Optionally stops all running instances.")
    public ApiResponse<ProcessDefinitionResponse> suspend(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "false") boolean suspendRunningInstances,
            @RequestParam(required = false) String reason) {
        return ApiResponse.success(processDefinitionService.suspend(id, suspendRunningInstances, reason));
    }

    @PostMapping("/{id}/activate")
    @Operation(summary = "Activate Process Definition", description = "Re-activates a previously suspended workflow definition.")
    public ApiResponse<ProcessDefinitionResponse> activate(@PathVariable UUID id) {
        return ApiResponse.success(processDefinitionService.activate(id));
    }

    @PostMapping("/{id}/archive")
    @Operation(summary = "Archive Process Definition", description = "Soft-deletes/archives a process definition to hide it from standard operational view.")
    public ApiResponse<Void> archive(
            @PathVariable UUID id,
            @RequestParam String reason,
            @RequestParam(defaultValue = "false") boolean force) {
        processDefinitionService.archive(id, reason, force);
        return ApiResponse.success(null);
    }

    @PutMapping("/{id}/owner")
    @Operation(summary = "Change Owner Team", description = "Changes the responsible owner team of a process definition.")
    public ApiResponse<ProcessDefinitionResponse> changeOwner(
            @PathVariable UUID id,
            @RequestParam UUID ownerTeamId) {
        return ApiResponse.success(processDefinitionService.changeOwner(id, ownerTeamId));
    }

    @GetMapping("/{id}/versions/diff")
    @Operation(summary = "Get Versions Diff", description = "Evaluates structural difference (added, removed, modified tasks or flows) between two BPMN versions.")
    public ApiResponse<BpmnDiffResponse> diffVersions(
            @PathVariable UUID id,
            @RequestParam int fromVersion,
            @RequestParam int toVersion) {
        return ApiResponse.success(processDefinitionService.diffVersions(id, fromVersion, toVersion));
    }

    @PostMapping("/{id}/migrate")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Migrate Instances Version", description = "Enqueues an asynchronous migration execution plan to move running instances into a newer BPMN version.")
    public ApiResponse<BackgroundJobResponse> migrate(
            @PathVariable UUID id,
            @RequestBody @Valid MigrateProcessInstanceRequest request) {
        return ApiResponse.success(processDefinitionService.migrate(id, request));
    }

    @PostMapping(value = "/validate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Validate BPMN XML", description = "Runs dry-run platform validation on a BPMN XML schema without deploying or persistence.")
    public ApiResponse<ValidateBpmnResponse> validateOnly(@RequestPart("file") MultipartFile file) {
        return ApiResponse.success(processDefinitionService.validateOnly(file));
    }

    @PutMapping("/{id}/metadata")
    @Operation(summary = "Update Metadata & Tags", description = "Updates process description and tags categorization.")
    public ApiResponse<ProcessDefinitionResponse> updateMetadata(
            @PathVariable UUID id,
            @RequestBody @Valid UpdateProcessMetadataRequest request) {
        return ApiResponse.success(processDefinitionService.updateMetadata(id, request));
    }
}
