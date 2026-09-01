package com.workflowplatform.core.processdefinition.interfaces.rest;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.port.in.*;
import com.workflowplatform.core.processdefinition.application.query.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.mapper.ProcessDefinitionRestMapper;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.*;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ProcessDefinitionPageResponse;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ProcessDefinitionVersionResponse;
import com.workflowplatform.core.processdefinition.interfaces.rest.response.ValidateBpmnResponse;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/process-definitions")
public class ProcessDefinitionController {

    private final DeployProcessDefinitionUseCase deploy;
    private final ListProcessDefinitionsUseCase list;
    private final GetProcessDefinitionByIdUseCase getDetail;
    private final GetProcessDefinitionVersionUseCase getVersion;
    private final SuspendProcessDefinitionUseCase suspend;
    private final ActivateProcessDefinitionUseCase activate;
    private final ArchiveProcessDefinitionUseCase archive;
    private final UnarchiveProcessDefinitionUseCase unarchive;
    private final ChangeProcessOwnerUseCase owner;
    private final UpdateProcessMetadataUseCase metadata;
    private final ValidateBpmnUseCase validate;
    private final DiffProcessDefinitionVersionsUseCase diff;
    private final ListReferencedTopicsUseCase topics;
    private final ListTagsMasterUseCase tags;
    private final MigrateProcessDefinitionUseCase migrate;
    private final MigratePreflightUseCase preflight;
    private final LookupProcessDefinitionsUseCase lookup;
    private final ProcessDefinitionRestMapper mapper;
    private final ActorContextPort actorContext;

    @PostMapping(value = "/deploy", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<?>> deploy(
            @RequestHeader("X-Environment-Id") UUID environmentId,
            @RequestPart("file") MultipartFile file,
            @RequestPart("request") DeployProcessDefinitionRequest request) throws Exception {
        // 1. Trích xuất Actor thực hiện
        UUID actorId = currentActorId();

        // 2. Chuyển đổi MultipartFile thành chuỗi XML
        String xmlContent = new String(file.getBytes(), StandardCharsets.UTF_8);
        String fileName = file.getOriginalFilename();

        // 3. Đóng gói thành Command thuần
        DeployProcessDefinitionCommand command = mapper.toCommand(
                environmentId,
                xmlContent,
                fileName,
                request,
                actorId);

        // 4. Đẩy xuống tầng Use Case xử lý
        var resultView = deploy.execute(command);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(mapper.toResponse(resultView)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<ProcessDefinitionPageResponse>> list(
            @RequestHeader("X-Environment-Id") UUID environmentId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID ownerTeamId,
            @RequestParam(required = false) String status) {
        // Trích xuất phạm vi Team Scopes của Actor hiện tại
        Set<UUID> scopeTeamIds = actorContext.findCurrentActor()
                .filter(actor -> !actor.isPlatformAdmin())
                .map(ActorPrincipal::teamScopeIds)
                .orElse(Set.of());

        var query = new ListProcessDefinitionsQuery(
                environmentId,
                page,
                pageSize,
                search,
                ownerTeamId,
                status,
                scopeTeamIds);

        var pageView = list.execute(query);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(pageView)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> getById(
            @RequestHeader("X-Environment-Id") UUID environmentId,
            @PathVariable UUID id) {
        var actorOpt = actorContext.findCurrentActor();
        boolean isPlatformAdmin = actorOpt.map(ActorPrincipal::isPlatformAdmin).orElse(false);
        Set<UUID> scopeTeamIds = actorOpt.map(ActorPrincipal::teamScopeIds).orElse(Set.of());

        var query = new GetProcessDefinitionByIdQuery(id, environmentId, scopeTeamIds, isPlatformAdmin);
        var detailView = getDetail.execute(query);

        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(detailView)));
    }

    @GetMapping("/{id}/versions/{versionNumber}")
    public ResponseEntity<ApiResponse<ProcessDefinitionVersionResponse>> getVersion(
            @PathVariable UUID id,
            @PathVariable int versionNumber) {
        var query = new GetProcessDefinitionVersionQuery(id, versionNumber);
        var versionView = getVersion.execute(query);

        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(versionView)));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> suspend(
            @PathVariable UUID id,
            @Valid @RequestBody SuspendProcessDefinitionRequest request) {
        var command = mapper.toCommand(id, request, currentActorId());
        var resultView = suspend.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(resultView)));
    }

    @PostMapping("/{id}/activate")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> activate(
            @PathVariable UUID id,
            @RequestBody ActivateProcessDefinitionRequest request) {
        var command = mapper.toCommand(id, request, currentActorId());
        var resultView = activate.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(resultView)));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> archive(
            @PathVariable UUID id,
            @Valid @RequestBody ArchiveProcessDefinitionRequest request) {
        var command = mapper.toCommand(id, request, currentActorId());
        var resultView = archive.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(resultView)));
    }

    @PostMapping("/{id}/unarchive")
    public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> unarchive(
            @PathVariable UUID id,
            @Valid @RequestBody UnarchiveProcessDefinitionRequest request) {
        var command = mapper.toCommand(id, request, currentActorId());
        var resultView = unarchive.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(resultView)));
    }

    @PutMapping("/{id}/owner")
    public ResponseEntity<?> owner(
            @PathVariable UUID id,
            @RequestBody ChangeOwnerRequest r) {
        return ResponseEntity.ok(
                mapper.toResponse(owner.execute(mapper.toCommand(id, r, new UUID(0L, 0L)))));
    }

    @PutMapping("/{id}/metadata")
    public ResponseEntity<?> metadata(
            @PathVariable UUID id,
            @RequestBody UpdateMetadataRequest r) {
        return ResponseEntity.ok(
                mapper.toResponse(metadata.execute(mapper.toCommand(id, r, new UUID(0L, 0L)))));
    }

    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<ValidateBpmnResponse>> validate(
            @Valid @RequestBody ValidateBpmnRequest request) {
        UUID actorId = actorContext.findCurrentActor()
                .map(ActorPrincipal::id)
                .orElseGet(UUID::randomUUID);

        ValidateBpmnCommand command = mapper.toCommand(request, actorId);
        var resultView = validate.execute(command);

        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(resultView)));
    }

    @GetMapping("/{id}/versions/diff")
    public ResponseEntity<?> diff(
            @PathVariable UUID id,
            @RequestParam int fromVersion,
            @RequestParam int toVersion) {
        return ResponseEntity.ok(
                diff.execute(new DiffProcessDefinitionVersionsQuery(id, fromVersion, toVersion)));
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<?> topics(@PathVariable UUID id) {
        return ResponseEntity.ok(
                topics.execute(new ListReferencedTopicsQuery(id)));
    }

    @GetMapping("/tags-master")
    public ResponseEntity<?> tags(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(
                tags.execute(new ListTagsMasterQuery(search, limit)));
    }

    @PostMapping("/{id}/migrate")
    public ResponseEntity<?> migrate(
            @PathVariable UUID id,
            @RequestBody MigrateProcessDefinitionRequest r) {
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(migrate.execute(mapper.toCommand(id, r, new UUID(0L, 0L))));
    }

    @PostMapping("/{id}/migrate/preflight")
    public ResponseEntity<?> preflight(
            @PathVariable UUID id,
            @RequestBody MigratePreflightRequest r) {
        return ResponseEntity.ok(
                preflight.execute(new MigratePreflightQuery(id, r.targetVersion())));
    }

    @GetMapping("/lookup")
    public ResponseEntity<?> lookup(
            @RequestHeader("X-Environment-Id") UUID environmentId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(
                lookup.execute(new LookupProcessDefinitionsQuery(environmentId, Set.of(), search,
                        limit))
                        .stream()
                        .map(mapper::toResponse)
                        .toList());
    }

    private UUID currentActorId() {
        return actorContext.findCurrentActor()
                .map(ActorPrincipal::id)
                .orElseGet(UUID::randomUUID);
    }
}