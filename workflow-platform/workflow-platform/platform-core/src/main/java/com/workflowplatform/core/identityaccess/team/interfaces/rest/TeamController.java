package com.workflowplatform.core.identityaccess.team.interfaces.rest;

import com.workflowplatform.core.identityaccess.team.application.port.in.*;
import com.workflowplatform.core.identityaccess.team.application.query.*;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.mapper.TeamRestMapper;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.request.*;
import com.workflowplatform.core.identityaccess.team.interfaces.rest.response.*;
import com.workflowplatform.core.shared.interfaces.rest.response.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/teams")
@RequiredArgsConstructor
public class TeamController {

    private final CreateTeamUseCase create;
    private final GetTeamByIdUseCase get;
    private final ListTeamsUseCase list;
    private final UpdateTeamUseCase update;
    private final DeleteTeamUseCase delete;
    private final LookupTeamsUseCase lookup;
    private final GetTeamOwnershipSummaryUseCase ownership;
    private final TeamRestMapper mapper;

    @PostMapping
    public ResponseEntity<ApiResponse<TeamDetailResponse>> create(@Valid @RequestBody CreateTeamRequest request) {
        var command = mapper.toCommand(request);
        var view = create.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<TeamPageResponse>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "created_at") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection,
            @RequestParam(required = false) Boolean includeDeleted) {
        var query = new ListTeamsQuery(page, pageSize, search, sortBy, sortDirection, includeDeleted);
        var view = list.execute(query);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamDetailResponse>> get(@PathVariable UUID id) {
        var view = get.execute(new GetTeamByIdQuery(id));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<TeamDetailResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTeamRequest request) {
        var command = mapper.toCommand(id, request);
        var view = update.execute(command);
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) DeleteTeamRequest request) {
        var command = mapper.toCommand(id, request);
        delete.execute(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/lookup")
    public ResponseEntity<ApiResponse<List<TeamLookupResponse>>> lookup(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "20") int limit) {
        var views = lookup.execute(new LookupTeamsQuery(search, limit));
        return ResponseEntity.ok(ApiResponse.success(views.stream().map(mapper::toResponse).toList()));
    }

    @GetMapping("/{id}/ownership-summary")
    public ResponseEntity<ApiResponse<TeamOwnershipSummaryResponse>> ownership(@PathVariable UUID id) {
        var view = ownership.execute(new GetTeamOwnershipSummaryQuery(id));
        return ResponseEntity.ok(ApiResponse.success(mapper.toResponse(view)));
    }
}
