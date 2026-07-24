package com.workflowplatform.core.processdefinition;

import com.workflowplatform.core.backgroundjob.dto.BackgroundJobResponse;
import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.processdefinition.dto.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Process Definition", description = "APIs for managing BPMN process definitions on Zeebe")
public class ProcessDefinitionController {

    private final ProcessDefinitionService processDefinitionService;
    private final TagMasterRepository tagMasterRepository;

    @Operation(summary = "Deploy a new BPMN file", description = "UC-01 / UC-04: deploy a new process or a new version of an existing process")
    @PostMapping(value = "/process-definitions/deploy", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> deploy(
            @RequestHeader("X-Environment") String environment,
            @RequestPart("file") MultipartFile file,
            @RequestPart("request") @Valid DeployProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.deploy(environment, file, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List process definitions", description = "UC-02: list process definitions with pagination, search and filters")
    @GetMapping("/process-definitions")
    public ResponseEntity<PageResponse<ProcessDefinitionListItemResponse>> list(
            @RequestHeader("X-Environment") String environment,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "teamId", required = false) UUID teamId,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "tags", required = false) List<String> tags,
            @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(value = "sortDir", defaultValue = "desc") String sortDir) {
        PageResponse<ProcessDefinitionListItemResponse> response = processDefinitionService.list(
                environment, page, pageSize, status, teamId, search, tags, sortBy, sortDir);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get process definition detail", description = "UC-03: view diagram, versions and instance statistics of a process definition")
    @GetMapping("/process-definitions/{id}")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> getById(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestParam(value = "includeBpmn", defaultValue = "false") Boolean includeBpmn,
            @RequestParam(value = "includeVersions", defaultValue = "false") Boolean includeVersions) {
        ProcessDefinitionDetailResponse response = processDefinitionService.getById(environment, id, includeBpmn,
                includeVersions);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Get process definition version detail", description = "UC-03 Scenario 2: view BPMN content of a specific historical version")
    @GetMapping("/process-definitions/{id}/versions/{versionNumber}")
    public ResponseEntity<ApiResponse<ProcessDefinitionVersionResponse>> getVersion(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @PathVariable("versionNumber") Integer versionNumber) {
        ProcessDefinitionVersionResponse response = processDefinitionService.getVersion(environment, id, versionNumber);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Suspend process definition", description = "UC-05: block new instance creation at platform level (no Zeebe call)")
    @PostMapping("/process-definitions/{id}/suspend")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> suspend(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody(required = false) SuspendProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.suspend(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Activate process definition", description = "US-E1-012: reactivate a suspended process definition")
    @PostMapping("/process-definitions/{id}/activate")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> activate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        ProcessDefinitionResponse response = processDefinitionService.activate(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Archive process definition", description = "UC-07: soft-delete a process definition that is no longer used")
    @PostMapping("/process-definitions/{id}/archive")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> archive(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody ArchiveProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.archive(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Unarchive process definition", description = "US-E1-014: khôi phục quy trình đã bị lưu trữ trong thời gian ân hạn 30 ngày")
    @PostMapping("/process-definitions/{id}/unarchive")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> unarchive(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UnarchiveProcessDefinitionRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.unarchive(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Change process definition owner", description = "UC-08: assign an owning team to a process definition")
    @PutMapping("/process-definitions/{id}/owner")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> changeOwner(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody ChangeOwnerRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.changeOwner(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Diff two BPMN versions", description = "UC-09: compare added/removed/modified elements between two versions")
    @GetMapping("/process-definitions/{id}/versions/diff")
    public ResponseEntity<ApiResponse<VersionDiffResponse>> diffVersions(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestParam(value = "fromVersion") Integer fromVersion,
            @RequestParam(value = "toVersion") Integer toVersion) {
        VersionDiffResponse response = processDefinitionService.diffVersions(environment, id, fromVersion, toVersion);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Migrate running instances", description = "UC-10 / US-E1-011: di trú instances sang phiên bản đích dưới dạng background job")
    @PostMapping("/process-definitions/{id}/migrate")
    public ResponseEntity<ApiResponse<BackgroundJobResponse>> migrate(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody MigrateProcessDefinitionRequest request) {
        BackgroundJobResponse response = processDefinitionService.migrate(environment, id, request);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(ApiResponse.success(response));
    }

    @Operation(summary = "Preflight migration check", description = "US-004 Scenario 4: kiểm tra tính tương thích cấu trúc trước khi migrate")
    @PostMapping(value = "/process-definitions/{id}/migrate/preflight", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<MigratePreflightResponse>> migratePreflight(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @RequestPart(value = "bpmn_file", required = false) MultipartFile bpmnFile,
            @RequestPart(value = "request", required = false) MigratePreflightRequest request) {
        MigratePreflightResponse response = processDefinitionService.migratePreflight(environment, id, bpmnFile,
                request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Validate BPMN file", description = "UC-11: dry-run validation of a BPMN file before deployment")
    @PostMapping(value = "/process-definitions/validate", consumes = "multipart/form-data")
    public ResponseEntity<ApiResponse<ValidateBpmnResponse>> validate(
            @RequestHeader("X-Environment") String environment,
            @RequestPart("file") MultipartFile file) {
        ValidateBpmnResponse response = processDefinitionService.validate(environment, file);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Update process definition metadata", description = "UC-12: update description and tags of a process definition")
    @PutMapping("/process-definitions/{id}/metadata")
    public ResponseEntity<ApiResponse<ProcessDefinitionResponse>> updateMetadata(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateMetadataRequest request) {
        ProcessDefinitionResponse response = processDefinitionService.updateMetadata(environment, id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "List referenced topics (Impact Analysis)", description = "US-E1-013: phân tích danh sách topic BPMN này tham chiếu")
    @GetMapping("/process-definitions/{id}/topics")
    public ResponseEntity<ApiResponse<List<ReferencedTopicResponse>>> listReferencedTopics(
            @RequestHeader("X-Environment") String environment,
            @PathVariable("id") UUID id) {
        List<ReferencedTopicResponse> response = processDefinitionService.listReferencedTopics(environment, id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "List standard master tags", description = "REM-11: tải danh sách các nhãn phân loại chuẩn hóa dùng cho autocomplete")
    @GetMapping("/tags-master")
    public ResponseEntity<PageResponse<TagsMasterResponse>> listMasterTags(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "1000") Integer pageSize,
            @RequestParam(value = "search", required = false) String search) {
        Page<TagMasterEntity> pageResult = tagMasterRepository.searchTags(search, PageRequest.of(page - 1, pageSize));
        return ResponseEntity.ok(
                PageResponse.fromPage(pageResult, entity -> new TagsMasterResponse(entity.getId(), entity.getName())));
    }

    @Operation(summary = "Kiểm tra nhanh sự tồn tại của Process Key", description = "US-011: Blur validate kiểm tra sự tồn tại trong phân quyền để ngăn chặn nhập sai")
    @GetMapping("/exists")
    public ResponseEntity<ApiResponse<ProcessDefinitionExistsResponse>> checkProcessKeyExists(
            @RequestHeader("X-Environment") String environment,
            @RequestParam("processKey") String processKey) {
        ProcessDefinitionExistsResponse response = processDefinitionService.checkExists(environment, processKey);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Lấy danh sách quy trình rút gọn để lookup nhanh", description = "SÓNG 2 (API 1): Trả về mảng JSON gọn phẳng, không phân trang, tối ưu Autocomplete")
    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<List<ProcessDefinitionLookupResponse>>> lookupActiveDefinitions(
            @RequestHeader("X-Environment") String environment) {
        List<ProcessDefinitionLookupResponse> lookupList = processDefinitionService
                .lookupActiveDefinitions(environment);
        return ResponseEntity.ok(ApiResponse.success(lookupList));
    }
}