package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.port.in.ListServiceTopicPermissionsUseCase;
import com.workflowplatform.core.integration.application.query.ListServiceTopicPermissionsQuery;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalListServiceTopicPermissionsUseCase
    implements ListServiceTopicPermissionsUseCase {
  private final ListServiceTopicPermissionsUseCase delegate;

  public TransactionalListServiceTopicPermissionsUseCase(
      ListServiceTopicPermissionsUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional(readOnly = true)
  public List<ServiceTopicPermissionView> execute(ListServiceTopicPermissionsQuery query) {
    return delegate.execute(query);
  }
}
