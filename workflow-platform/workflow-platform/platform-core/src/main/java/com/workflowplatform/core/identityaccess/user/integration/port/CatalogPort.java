package com.workflowplatform.core.identityaccess.user.integration.port;

import java.util.Set;
import java.util.UUID;

public interface CatalogPort {

    boolean allRolesExist(Set<String> roleNames);

    boolean allTeamsExist(Set<UUID> teamIds);
}