package com.workflowplatform.core.identityaccess.team;

import com.workflowplatform.core.identityaccess.team.dto.request.CreateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.DeleteTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.UpdateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamListItemResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamPageResponse;
import com.workflowplatform.core.identityaccess.team.service.TeamCommandService;
import com.workflowplatform.core.identityaccess.team.service.TeamQueryService;
import com.workflowplatform.core.shared.security.ActorContextPort;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.shared.web.ApiResponse;
import com.workflowplatform.core.shared.web.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {

  private final TeamCommandService commandService;
  private final TeamQueryService queryService;
  private final ActorContextPort actorContext;

  // ============================================================
  // CREATE
  // ============================================================

  @PostMapping
  public ResponseEntity<ApiResponse<TeamDetailResponse>> create(
      @Valid @RequestBody CreateTeamRequest request) {

    ActorPrincipal actor = actorContext.requireCurrentActor();

    TeamDetailResponse view = commandService.create(request, actor.id());

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(view));
  }

  // ============================================================
  // LIST
  // ============================================================

  @GetMapping
  public ResponseEntity<PageResponse<TeamListItemResponse>> list(
      @ModelAttribute ListTeamsRequest request) {

    TeamPageResponse page = queryService.list(request);

    return ResponseEntity.ok(
        PageResponse.of(
            page.items(), page.pagination().page(),
            page.pagination().pageSize(), page.pagination().totalItems()));
  }

  // ============================================================
  // DETAIL
  // ============================================================

  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<TeamDetailResponse>> detail(@PathVariable UUID id) {
    return ResponseEntity.ok(ApiResponse.success(queryService.detail(id)));
  }

  // ============================================================
  // UPDATE
  // ============================================================

  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<TeamDetailResponse>> update(
      @PathVariable UUID id, @Valid @RequestBody UpdateTeamRequest request) {

    ActorPrincipal actor = actorContext.requireCurrentActor();

    TeamDetailResponse view = commandService.update(id, request, actor.id());

    return ResponseEntity.ok(ApiResponse.success(view));
  }

  // ============================================================
  // DELETE
  // ============================================================

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(
      @PathVariable UUID id, @Valid @RequestBody(required = false) DeleteTeamRequest request) {

    ActorPrincipal actor = actorContext.requireCurrentActor();

    // Nếu body null → mọi validate sẽ fail sớm trong service (validateHighRiskConfirmation)
    DeleteTeamRequest safeRequest =
        request == null ? new DeleteTeamRequest(null, false, null) : request;

    commandService.delete(id, safeRequest, actor.id());

    return ResponseEntity.noContent().build();
  }

  // ============================================================
  // LOOKUP
  // ============================================================

  @GetMapping("/lookup")
  public ResponseEntity<ApiResponse<List<TeamLookupResponse>>> lookup(
      @RequestParam(required = false) String search, @RequestParam(defaultValue = "20") int limit) {

    return ResponseEntity.ok(ApiResponse.success(queryService.lookup(search, limit)));
  }

  // ============================================================
  // OWNERSHIP SUMMARY
  // ============================================================

  @GetMapping("/{id}/ownership-summary")
  public ResponseEntity<ApiResponse<TeamOwnershipSummaryResponse>> ownership(
      @PathVariable UUID id) {

    return ResponseEntity.ok(ApiResponse.success(queryService.ownershipSummary(id)));
  }
}
