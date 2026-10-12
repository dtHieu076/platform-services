package com.workflowplatform.core.identityaccess.user.integration.adapter;

import com.workflowplatform.core.identityaccess.user.integration.RoleCatalogPort;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class RoleCatalogAdapter implements RoleCatalogPort {

  @Override
  public boolean allRolesExist(Set<String> roleNames) {
    // Placeholder — role catalog tĩnh, mọi role đều hợp lệ.
    return true;
  }
}
