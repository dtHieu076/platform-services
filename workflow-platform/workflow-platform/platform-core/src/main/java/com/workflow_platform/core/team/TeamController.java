package com.workflow_platform.core.team;

import com.workflow_platform.core.common.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {
    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Object>> createTeam(@RequestBody Object dto) {
        return ResponseEntity.ok(new ApiResponse<>(true, teamService.createTeam(dto), "Created successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Object>>> listTeams() {
        return ResponseEntity.ok(new ApiResponse<>(true, teamService.listTeams(), "Fetched successfully"));
    }
}
