package com.workflowplatform.core.identityaccess.user.integration;

import java.util.Set;

public interface RoleCatalogPort {
  boolean allRolesExist(Set<String> roleNames);
}
