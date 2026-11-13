package com.workflowplatform.core.selfhealing.api.controller;

import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ApproveCatalogSuggestionRequest;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.CatalogSuggestionResponse;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.CreateErrorCatalogEntryRequest;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ErrorCatalogEntryResponse;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.ListCatalogRequest;
import com.workflowplatform.core.selfhealing.api.dto.CatalogContracts.UpdateErrorCatalogEntryRequest;
import com.workflowplatform.core.selfhealing.service.ErrorCatalogService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/selfhealing/catalog")
@RequiredArgsConstructor
public class ErrorCatalogController {

  private final ErrorCatalogService service;
  private final EnvironmentResolver environments;
  private final ActorContextPort actorContext;

  @GetMapping
  public ResponseEntity<PageResponse<ErrorCatalogEntryResponse>> list(
      @RequestHeader("X-Environment") String environment,
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "20") int pageSize,
      @RequestParam(required = false) String source,
      @RequestParam(required = false) String suggestionStatus,
      @RequestParam(required = false) Boolean enabled,
      @RequestParam(required = false) UUID processDefinitionId,
      @RequestParam(required = false) String jobType,
      @RequestParam(required = false) String search) {
    UUID envId = environments.resolve(environment);
    var req =
        new ListCatalogRequest(
            page,
            pageSize,
            source,
            suggestionStatus,
            enabled,
            processDefinitionId,
            jobType,
            search);
    var result = service.list(envId, req);
    return ResponseEntity.ok(
        PageResponse.of(result.items(), result.page(), result.pageSize(), result.totalItems()));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<ErrorCatalogEntryResponse>> detail(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environments.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(service.detail(envId, id)));
  }

  @PostMapping
  public ResponseEntity<ApiResponse<ErrorCatalogEntryResponse>> create(
      @RequestHeader("X-Environment") String environment,
      @RequestBody CreateErrorCatalogEntryRequest request) {
    UUID envId = environments.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(service.create(envId, request, actorId)));
  }

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<ErrorCatalogEntryResponse>> update(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody UpdateErrorCatalogEntryRequest request) {
    UUID envId = environments.resolve(environment);
    UUID actorId = currentActorId();
    return ResponseEntity.ok(ApiResponse.success(service.update(envId, id, request, actorId)));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-Environment") String environment, @PathVariable UUID id) {
    UUID envId = environments.resolve(environment);
    UUID actorId = currentActorId();
    service.delete(envId, id, actorId);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/suggestions")
  public ResponseEntity<ApiResponse<List<CatalogSuggestionResponse>>> suggestions(
      @RequestHeader("X-Environment") String environment) {
    UUID envId = environments.resolve(environment);
    return ResponseEntity.ok(ApiResponse.success(service.listSuggestions(envId)));
  }

  @PostMapping("/{id}/approve-suggestion")
  public ResponseEntity<ApiResponse<ErrorCatalogEntryResponse>> approve(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody(required = false) ApproveCatalogSuggestionRequest request) {
    UUID envId = environments.resolve(environment);
    UUID actorId = currentActorId();
    var payload = request == null ? new ApproveCatalogSuggestionRequest(null) : request;
    return ResponseEntity.ok(
        ApiResponse.success(service.approveSuggestion(envId, id, payload, actorId)));
  }

  @PostMapping("/{id}/reject-suggestion")
  public ResponseEntity<ApiResponse<ErrorCatalogEntryResponse>> reject(
      @RequestHeader("X-Environment") String environment,
      @PathVariable UUID id,
      @RequestBody(required = false) ApproveCatalogSuggestionRequest request) {
    UUID envId = environments.resolve(environment);
    UUID actorId = currentActorId();
    var payload = request == null ? new ApproveCatalogSuggestionRequest(null) : request;
    return ResponseEntity.ok(
        ApiResponse.success(service.rejectSuggestion(envId, id, payload, actorId)));
  }

  private UUID currentActorId() {
    return actorContext.findCurrentActor().map(ActorPrincipal::id).orElse(null);
  }
}
