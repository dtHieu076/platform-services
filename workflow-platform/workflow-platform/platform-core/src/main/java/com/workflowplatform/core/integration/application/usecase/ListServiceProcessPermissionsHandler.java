package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServiceProcessPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceProcessPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceProcessPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceProcessPermissionView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListServiceProcessPermissionsHandler implements ListServiceProcessPermissionsUseCase {

  private final ServiceProcessPermissionRepositoryPort permissions;

  @Override
  public List<ServiceProcessPermissionView> execute(ListServiceProcessPermissionsQuery query) {
    return permissions.list(query.serviceId());
  }
}
