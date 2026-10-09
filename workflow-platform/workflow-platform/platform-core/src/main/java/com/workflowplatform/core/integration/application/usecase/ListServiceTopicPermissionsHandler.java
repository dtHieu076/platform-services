package com.workflowplatform.core.integration.application.usecase;

import com.workflowplatform.core.integration.application.port.in.ListServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.port.out.ServiceTopicPermissionRepositoryPort;
import com.workflowplatform.core.integration.application.query.ListServiceTopicPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ListServiceTopicPermissionsHandler implements ListServiceTopicPermissionsUseCase {

  private final ServiceTopicPermissionRepositoryPort permissions;

  @Override
  public List<ServiceTopicPermissionView> execute(ListServiceTopicPermissionsQuery query) {
    return permissions.list(query.serviceId());
  }
}
