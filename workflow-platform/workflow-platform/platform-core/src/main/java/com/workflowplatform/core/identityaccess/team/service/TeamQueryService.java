package com.workflowplatform.core.identityaccess.team.service;

import com.workflowplatform.core.identityaccess.team.dto.request.ListTeamsRequest;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamDetailResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamLookupResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamOwnershipSummaryResponse;
import com.workflowplatform.core.identityaccess.team.dto.response.TeamPageResponse;
import java.util.List;
import java.util.UUID;

public interface TeamQueryService {

  TeamPageResponse list(ListTeamsRequest request);

  TeamDetailResponse detail(UUID teamId);

  List<TeamLookupResponse> lookup(String search, int limit);

  TeamOwnershipSummaryResponse ownershipSummary(UUID teamId);
}
