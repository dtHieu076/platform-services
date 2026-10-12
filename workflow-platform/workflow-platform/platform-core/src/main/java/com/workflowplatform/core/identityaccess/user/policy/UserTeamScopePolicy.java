package com.workflowplatform.core.identityaccess.user.policy;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UserTeamScopePolicy {

  public void validateReplaceScopes(Set<UUID> requestedTeamIds, boolean allTeamsExist) {
    Objects.requireNonNull(requestedTeamIds, "requestedTeamIds");
    if (!allTeamsExist) {
      throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "UNKNOWN_TEAM_SCOPE");
    }
  }
}
