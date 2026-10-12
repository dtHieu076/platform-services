package com.workflowplatform.core.processdefinition;

import com.workflowplatform.core.processdefinition.dto.request.*;
import com.workflowplatform.core.processdefinition.dto.response.*;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionCommandService;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionDeploymentService;
import com.workflowplatform.core.processdefinition.service.ProcessDefinitionQueryService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/process-definitions")
public class ProcessDefinitionController {

  private final ProcessDefinitionCommandService commandService;
  private final ProcessDefinitionDeploymentService deploymentService;
  private final ProcessDefinitionQueryService queryService;
  private final EnvironmentResolver environmentResolver;
  private final ActorContextPort actorContext;

  // ============================================================
  // DEPLOY
  // ============================================================

  @PostMapping(value = "/deploy", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> deploy(
      @RequestHeader("X-Environment") String environment,
      @RequestPart("file") MultipartFile file,
      @Valid @RequestPart("request") DeployProcessDefinitionRequest request)
      throws Exception {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    String bpmnContent = new String(file.getBytes(), StandardCharsets.UTF_8);
    String fileName = file.getOriginalFilename();

    ProcessDefinitionDetailResponse response =
        deploymentService.deploy(environmentId, bpmnContent, fileName, request, actorId);

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
  }

  // ============================================================
  // LIST / DETAIL
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<ProcessDefinitionResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @ModelAttribute ListProcessDefinitionsRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    ProcessDefinitionPageResponse page = queryService.list(environmentId, request, actor);

    return ResponseEntity.ok(
        PageResponse.of(page.items(), page.page(), page.pageSize(), page.totalItems()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> getById(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(ApiResponse.success(queryService.getById(id, environmentId, actor)));
  }

  @GetMapping("/{id}/versions/{versionNumber}")
  public ResponseEntity<ApiResponse<ProcessDefinitionVersionResponse>> getVersion(
      @PathVariable UUID id, @PathVariable int versionNumber) {

    return ResponseEntity.ok(ApiResponse.success(queryService.getVersion(id, versionNumber)));
  }

  // ============================================================
  // LIFECYCLE — SUSPEND / ACTIVATE / ARCHIVE / UNARCHIVE
  // ============================================================

  @PostMapping("/{id}/suspend")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> suspend(
      @PathVariable UUID id, @Valid @RequestBody SuspendProcessDefinitionRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(commandService.suspend(id, request, currentActorId())));
  }

  @PostMapping("/{id}/activate")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> activate(
      @PathVariable UUID id, @RequestBody ActivateProcessDefinitionRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(commandService.activate(id, request, currentActorId())));
  }

  @PostMapping("/{id}/archive")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> archive(
      @PathVariable UUID id, @Valid @RequestBody ArchiveProcessDefinitionRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(commandService.archive(id, request, currentActorId())));
  }

  @PostMapping("/{id}/unarchive")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> unarchive(
      @PathVariable UUID id, @Valid @RequestBody UnarchiveProcessDefinitionRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(commandService.unarchive(id, request, currentActorId())));
  }

  // ============================================================
  // OWNER / METADATA
  // ============================================================

  @PutMapping("/{id}/owner")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> changeOwner(
      @PathVariable UUID id, @RequestBody ChangeOwnerRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(commandService.changeOwner(id, request, currentActorId())));
  }

  @PutMapping("/{id}/metadata")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailResponse>> updateMetadata(
      @PathVariable UUID id, @RequestBody UpdateMetadataRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(commandService.updateMetadata(id, request, currentActorId())));
  }

  // ============================================================
  // VALIDATE BPMN (dry-run)
  // ============================================================

  @PostMapping("/validate")
  public ResponseEntity<ApiResponse<ValidateBpmnResponse>> validate(
      @Valid @RequestBody ValidateBpmnRequest request) {

    return ResponseEntity.ok(
        ApiResponse.success(deploymentService.validate(request, currentActorId())));
  }

  // ============================================================
  // DIFF / TOPICS / TAGS
  // ============================================================

  @GetMapping("/{id}/versions/diff")
  public ResponseEntity<VersionDiffResponse> diff(
      @PathVariable UUID id, @RequestParam int fromVersion, @RequestParam int toVersion) {

    return ResponseEntity.ok(queryService.diffVersions(id, fromVersion, toVersion));
  }

  @GetMapping("/{id}/topics")
  public ResponseEntity<ApiResponse<List<ReferencedTopicResponse>>> topics(@PathVariable UUID id) {

    return ResponseEntity.ok(ApiResponse.success(queryService.listReferencedTopics(id)));
  }

  @GetMapping("/tags-master")
  public ResponseEntity<List<TagMasterResponse>> tags(
      @RequestParam(required = false) String search, @RequestParam(defaultValue = "20") int limit) {

    return ResponseEntity.ok(queryService.listTagsMaster(new ListTagsMasterRequest(search, limit)));
  }

  // ============================================================
  // MIGRATE
  // ============================================================

  @PostMapping("/{id}/migrate")
  public ResponseEntity<MigrationRequestResponse> migrate(
      @PathVariable UUID id, @RequestBody MigrateProcessDefinitionRequest request) {

    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(commandService.migrate(id, request, currentActorId()));
  }

  @PostMapping("/{id}/migrate/preflight")
  public ResponseEntity<MigrationPreflightResponse> preflight(
      @PathVariable UUID id, @RequestParam int targetVersion) {

    return ResponseEntity.ok(queryService.migratePreflight(id, targetVersion));
  }

  // ============================================================
  // LOOKUP
  // ============================================================

  @GetMapping("/lookup")
  public ResponseEntity<List<ProcessDefinitionLookupResponse>> lookup(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "20") int limit) {

    ActorPrincipal actor = actorContext.requireCurrentActor();

    return ResponseEntity.ok(
        queryService.lookup(
            environmentId, actor, new LookupProcessDefinitionsRequest(search, limit)));
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  /**
   * Giữ behavior code cũ: fallback random UUID khi không có actor. Áp dụng cho các endpoint mutate
   * (deploy, suspend, ...).
   */
  private UUID currentActorId() {
    return actorContext.findCurrentActor().map(ActorPrincipal::id).orElseGet(UUID::randomUUID);
  }
}
