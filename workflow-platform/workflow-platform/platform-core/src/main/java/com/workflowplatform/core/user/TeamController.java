package com.workflowplatform.core.user;

import com.workflowplatform.core.common.response.ApiResponse;
import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.user.dto.CreateTeamRequest;
import com.workflowplatform.core.user.dto.TeamResponse;
import com.workflowplatform.core.user.dto.UpdateTeamRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * REST controller for Team management.
 * Teams are the base scoping unit used by UC-08 (process ownership) and UC-50
 * (user scope).
 */
@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
@Tag(name = "Team", description = "APIs for managing teams used as the base scoping unit for RBAC")
public class TeamController {

    private final TeamService teamService;

    @Operation(summary = "Create a team", description = "Register a new team/business unit for ownership and scope assignment")
    @PostMapping
    public ResponseEntity<ApiResponse<TeamResponse>> create(@Valid @RequestBody CreateTeamRequest request) {
        TeamResponse response = teamService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response));
    }

    @Operation(summary = "List teams", description = "List all registered teams")
    @GetMapping
    public ResponseEntity<PageResponse<TeamResponse>> list(
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize,
            @RequestParam(value = "search", required = false) String search) {
        PageResponse<TeamResponse> response = teamService.list(page, pageSize, search);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Get team detail", description = "Get a single team by id")
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamResponse>> getById(@PathVariable("id") UUID id) {
        TeamResponse response = teamService.getById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Update a team", description = "Update team display name and description")
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamResponse>> update(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateTeamRequest request) {
        TeamResponse response = teamService.update(id, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @Operation(summary = "Delete a team", description = "Soft-delete a team, guarding against processes/services still owned by it")
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable("id") UUID id) {
        teamService.delete(id);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}