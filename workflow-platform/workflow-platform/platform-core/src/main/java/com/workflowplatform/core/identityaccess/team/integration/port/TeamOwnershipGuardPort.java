package com.workflowplatform.core.identityaccess.team.integration.port;

import com.workflowplatform.core.identityaccess.team.dto.TeamContracts.TeamOwnershipSummaryResponse;
import java.util.UUID;

public interface TeamOwnershipGuardPort {

  TeamOwnershipSummaryResponse summarize(UUID teamId);
}