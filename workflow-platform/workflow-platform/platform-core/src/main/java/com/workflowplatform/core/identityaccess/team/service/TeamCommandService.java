package com.workflowplatform.core.identityaccess.team.service;

import com.workflowplatform.core.identityaccess.team.dto.request.CreateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.DeleteTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.request.UpdateTeamRequest;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamDetailResponse;
import java.util.UUID;

public interface TeamCommandService {

  TeamDetailResponse create(CreateTeamRequest request, UUID actorId);

  TeamDetailResponse update(UUID teamId, UpdateTeamRequest request, UUID actorId);

  void delete(UUID teamId, DeleteTeamRequest request, UUID actorId);
}
