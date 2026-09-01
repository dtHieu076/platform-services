package com.workflowplatform.core.identityaccess.user.application.port.out;

import java.util.Set;

public interface RoleCatalogPort {
    boolean allRolesExist(Set<String> roleNames);
}
