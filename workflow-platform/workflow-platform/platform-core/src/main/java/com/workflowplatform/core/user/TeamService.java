package com.workflowplatform.core.user;

import com.workflowplatform.core.common.response.PageResponse;
import com.workflowplatform.core.user.dto.CreateTeamRequest;
import com.workflowplatform.core.user.dto.TeamResponse;
import com.workflowplatform.core.user.dto.UpdateTeamRequest;

import java.util.UUID;

/**
 * Service contract for Team use cases.
 */
public interface TeamService {

    // Create a new team
    TeamResponse create(CreateTeamRequest request);

    // List teams with search
    PageResponse<TeamResponse> list(Integer page, Integer pageSize, String search);

    // Get a single team by id
    TeamResponse getById(UUID id);

    // Update team display name/description
    TeamResponse update(UUID id, UpdateTeamRequest request);

    // Soft-delete a team
    void delete(UUID id);
}
