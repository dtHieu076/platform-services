package com.workflowplatform.core.processdefinition.interfaces.rest;

import com.workflowplatform.core.processdefinition.application.command.DeployProcessDefinitionCommand;
import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.port.in.*;
import com.workflowplatform.core.processdefinition.application.query.*;
import com.workflowplatform.core.processdefinition.application.view.MigrationPreflightView;
import com.workflowplatform.core.processdefinition.application.view.MigrationRequestView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionDetailView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionLookupView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionVersionView;
import com.workflowplatform.core.processdefinition.application.view.ProcessDefinitionView;
import com.workflowplatform.core.processdefinition.application.view.ReferencedTopicView;
import com.workflowplatform.core.processdefinition.application.view.TagMasterView;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;
import com.workflowplatform.core.processdefinition.application.view.VersionDiffView;
import com.workflowplatform.core.processdefinition.interfaces.rest.mapper.ProcessDefinitionRestMapper;
import com.workflowplatform.core.processdefinition.interfaces.rest.request.*;
import com.workflowplatform.core.shared.application.security.ActorContextPort;
import com.workflowplatform.core.shared.application.security.ActorPrincipal;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import com.workflowplatform.core.shared.interfaces.rest.response.PageResponse;
import com.workflowplatform.core.systemconfig.application.port.in.EnvironmentResolver;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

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
  private final EnvironmentResolver environmentResolver;

  /* ============================================================
   *  DEPLOY
   * ============================================================ */
  @PostMapping(value = "/deploy", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailView>> deploy(
      @RequestHeader("X-Environment") String environment,
      @RequestPart("file") MultipartFile file,
      @Valid @RequestPart("request") DeployProcessDefinitionRequest request)
      throws Exception {

    UUID environmentId = environmentResolver.resolve(environment);
    UUID actorId = currentActorId();
    String bpmnContent = new String(file.getBytes(), StandardCharsets.UTF_8);
    String fileName = file.getOriginalFilename();

    DeployProcessDefinitionCommand command =
        mapper.toCommand(environmentId, bpmnContent, fileName, request, actorId);

    ProcessDefinitionDetailView view = deploy.execute(command);

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(view));
  }

  /* ============================================================
   *  LIST
   * ============================================================ */
  @GetMapping
  public ResponseEntity<PageResponse<ProcessDefinitionView>> list(
      @RequestHeader("X-Environment") String environment,
      @ModelAttribute ListProcessDefinitionsRequest request) {

    UUID environmentId = environmentResolver.resolve(environment);
    ActorPrincipal actor = actorContext.requireCurrentActor();
    var query = mapper.toQuery(environmentId, request, actor);
    var result = list.execute(query);

    return ResponseEntity.ok(mapper.toPageResponse(result));
  }

  /* ============================================================
   *  GET BY ID
   * ============================================================ */
  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailView>> getById(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {

    UUID environmentId = environmentResolver.resolve(environment);

    var actorOpt = actorContext.findCurrentActor();
    boolean isPlatformAdmin = actorOpt.map(ActorPrincipal::isPlatformAdmin).orElse(false);
    Set<UUID> scopeTeamIds = actorOpt.map(ActorPrincipal::teamScopeIds).orElse(Set.of());

    var query = new GetProcessDefinitionByIdQuery(id, environmentId, scopeTeamIds, isPlatformAdmin);
    ProcessDefinitionDetailView detailView = getDetail.execute(query);

    return ResponseEntity.ok(ApiResponse.success(detailView));
  }

  /* ============================================================
   *  GET VERSION
   * ============================================================ */
  @GetMapping("/{id}/versions/{versionNumber}")
  public ResponseEntity<ApiResponse<ProcessDefinitionVersionView>> getVersion(
      @PathVariable UUID id, @PathVariable int versionNumber) {
    var query = new GetProcessDefinitionVersionQuery(id, versionNumber);
    ProcessDefinitionVersionView versionView = getVersion.execute(query);

    return ResponseEntity.ok(ApiResponse.success(versionView));
  }

  /* ============================================================
   *  SUSPEND
   * ============================================================ */
  @PostMapping("/{id}/suspend")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailView>> suspend(
      @PathVariable UUID id, @Valid @RequestBody SuspendProcessDefinitionRequest request) {
    var command = mapper.toCommand(id, request, currentActorId());
    ProcessDefinitionDetailView resultView = suspend.execute(command);
    return ResponseEntity.ok(ApiResponse.success(resultView));
  }

  /* ============================================================
   *  ACTIVATE
   * ============================================================ */
  @PostMapping("/{id}/activate")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailView>> activate(
      @PathVariable UUID id, @RequestBody ActivateProcessDefinitionRequest request) {
    var command = mapper.toCommand(id, request, currentActorId());
    ProcessDefinitionDetailView resultView = activate.execute(command);
    return ResponseEntity.ok(ApiResponse.success(resultView));
  }

  /* ============================================================
   *  ARCHIVE
   * ============================================================ */
  @PostMapping("/{id}/archive")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailView>> archive(
      @PathVariable UUID id, @Valid @RequestBody ArchiveProcessDefinitionRequest request) {
    var command = mapper.toCommand(id, request, currentActorId());
    ProcessDefinitionDetailView resultView = archive.execute(command);
    return ResponseEntity.ok(ApiResponse.success(resultView));
  }

  /* ============================================================
   *  UNARCHIVE
   * ============================================================ */
  @PostMapping("/{id}/unarchive")
  public ResponseEntity<ApiResponse<ProcessDefinitionDetailView>> unarchive(
      @PathVariable UUID id, @Valid @RequestBody UnarchiveProcessDefinitionRequest request) {
    var command = mapper.toCommand(id, request, currentActorId());
    ProcessDefinitionDetailView resultView = unarchive.execute(command);
    return ResponseEntity.ok(ApiResponse.success(resultView));
  }

  /* ============================================================
   *  CHANGE OWNER
   * ============================================================ */
  @PutMapping("/{id}/owner")
  public ResponseEntity<ProcessDefinitionDetailView> owner(
      @PathVariable UUID id, @RequestBody ChangeOwnerRequest r) {
    return ResponseEntity.ok(owner.execute(mapper.toCommand(id, r, new UUID(0L, 0L))));
  }

  /* ============================================================
   *  UPDATE METADATA
   * ============================================================ */
  @PutMapping("/{id}/metadata")
  public ResponseEntity<ProcessDefinitionDetailView> metadata(
      @PathVariable UUID id, @RequestBody UpdateMetadataRequest r) {
    return ResponseEntity.ok(metadata.execute(mapper.toCommand(id, r, new UUID(0L, 0L))));
  }

  /* ============================================================
   *  VALIDATE BPMN (dry-run)
   * ============================================================ */
  @PostMapping("/validate")
  public ResponseEntity<ApiResponse<ValidateBpmnView>> validate(
      @Valid @RequestBody ValidateBpmnRequest request) {
    UUID actorId =
        actorContext.findCurrentActor().map(ActorPrincipal::id).orElseGet(UUID::randomUUID);

    ValidateBpmnCommand command = mapper.toCommand(request, actorId);
    ValidateBpmnView resultView = validate.execute(command);

    return ResponseEntity.ok(ApiResponse.success(resultView));
  }

  /* ============================================================
   *  DIFF VERSIONS
   * ============================================================ */
  @GetMapping("/{id}/versions/diff")
  public ResponseEntity<VersionDiffView> diff(
      @PathVariable UUID id, @RequestParam int fromVersion, @RequestParam int toVersion) {
    return ResponseEntity.ok(
        diff.execute(new DiffProcessDefinitionVersionsQuery(id, fromVersion, toVersion)));
  }

  /* ============================================================
   *  REFERENCED TOPICS
   * ============================================================ */
  @GetMapping("/{id}/topics")
  public ResponseEntity<ApiResponse<List<ReferencedTopicView>>> topics(@PathVariable UUID id) {
    return ResponseEntity.ok(
        ApiResponse.success(topics.execute(new ListReferencedTopicsQuery(id))));
  }

  /* ============================================================
   *  TAGS MASTER
   * ============================================================ */
  @GetMapping("/tags-master")
  public ResponseEntity<List<TagMasterView>> tags(
      @RequestParam(required = false) String search, @RequestParam(defaultValue = "20") int limit) {
    return ResponseEntity.ok(tags.execute(new ListTagsMasterQuery(search, limit)));
  }

  /* ============================================================
   *  MIGRATE
   * ============================================================ */
  @PostMapping("/{id}/migrate")
  public ResponseEntity<MigrationRequestView> migrate(
      @PathVariable UUID id, @RequestBody MigrateProcessDefinitionRequest r) {
    return ResponseEntity.status(HttpStatus.ACCEPTED)
        .body(migrate.execute(mapper.toCommand(id, r, new UUID(0L, 0L))));
  }

  /* ============================================================
   *  MIGRATE PREFLIGHT
   * ============================================================ */
  @PostMapping("/{id}/migrate/preflight")
  public ResponseEntity<MigrationPreflightView> preflight(
      @PathVariable UUID id, @RequestBody MigratePreflightRequest r) {
    return ResponseEntity.ok(preflight.execute(new MigratePreflightQuery(id, r.targetVersion())));
  }

  /* ============================================================
   *  LOOKUP
   * ============================================================ */
  @GetMapping("/lookup")
  public ResponseEntity<List<ProcessDefinitionLookupView>> lookup(
      @RequestHeader("X-Environment-Id") UUID environmentId,
      @RequestParam(required = false) String search,
      @RequestParam(defaultValue = "20") int limit) {
    return ResponseEntity.ok(
        lookup.execute(new LookupProcessDefinitionsQuery(environmentId, Set.of(), search, limit)));
  }

  /* ============================================================
   *  HELPERS
   * ============================================================ */
  private UUID currentActorId() {
    return actorContext.findCurrentActor().map(ActorPrincipal::id).orElseGet(UUID::randomUUID);
  }
}
