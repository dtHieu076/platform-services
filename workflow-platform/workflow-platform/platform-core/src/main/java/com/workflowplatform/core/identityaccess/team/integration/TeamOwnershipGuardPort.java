package com.workflowplatform.core.identityaccess.team.integration;

import com.workflowplatform.core.identityaccess.team.dto.response.TeamOwnershipSummaryResponse;
import java.util.UUID;

public interface TeamOwnershipGuardPort {

  TeamOwnershipSummaryResponse summarize(UUID teamId);
}
