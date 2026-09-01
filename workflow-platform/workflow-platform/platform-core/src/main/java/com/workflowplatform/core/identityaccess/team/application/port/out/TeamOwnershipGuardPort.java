package com.workflowplatform.core.identityaccess.team.application.port.out;

import com.workflowplatform.core.identityaccess.team.application.view.TeamOwnershipSummaryView;
import java.util.UUID;

public interface TeamOwnershipGuardPort {
    TeamOwnershipSummaryView summarize(UUID teamId);
}
