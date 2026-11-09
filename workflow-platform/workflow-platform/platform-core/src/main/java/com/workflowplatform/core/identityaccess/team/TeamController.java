package com.workflowplatform.core.identityaccess.team;

import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.CreateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.DeleteTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamListItemResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamPageResponse;
import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.UpdateTeamRequest;
import com.workflowplatform.core.identityaccess.team.service.TeamService;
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

    private final TeamService teamService;

    @PostMapping
    public ResponseEntity<ApiResponse<TeamDetailResponse>> create(
            @Valid @RequestBody CreateTeamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(teamService.create(request)));
    }

    @GetMapping
    public ResponseEntity<PageResponse<TeamListItemResponse>> list(
            @ModelAttribute ListTeamsRequest request) {
        TeamPageResponse page = teamService.list(request);
        return ResponseEntity.ok(
                PageResponse.of(
                        page.items(),
                        page.pagination().page(),
                        page.pagination().pageSize(),
                        page.pagination().totalItems()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamDetailResponse>> detail(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(teamService.detail(id)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamDetailResponse>> update(
            @PathVariable UUID id, @Valid @RequestBody UpdateTeamRequest request) {
        return ResponseEntity.ok(ApiResponse.success(teamService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id, @Valid @RequestBody(required = false) DeleteTeamRequest request) {

        // Nếu body null → validateHighRiskConfirmation sẽ fail sớm với message rõ ràng
        DeleteTeamRequest safeRequest = request == null ? new DeleteTeamRequest(null, false, null) : request;

        teamService.delete(id, safeRequest);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<List<TeamLookupResponse>>> lookup(
            @RequestParam(required = false) String search, @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(ApiResponse.success(teamService.lookup(search, limit)));
    }

    @GetMapping("/{id}/ownership-summary")
    public ResponseEntity<ApiResponse<TeamOwnershipSummaryResponse>> ownership(
            @PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.success(teamService.ownershipSummary(id)));
    }
}