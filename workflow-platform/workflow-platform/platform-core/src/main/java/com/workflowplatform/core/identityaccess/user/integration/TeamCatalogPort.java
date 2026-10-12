package com.workflowplatform.core.identityaccess.user.integration;

import java.util.Set;
import java.util.UUID;

public interface TeamCatalogPort {
  boolean allTeamsExist(Set<UUID> teamIds);
}
