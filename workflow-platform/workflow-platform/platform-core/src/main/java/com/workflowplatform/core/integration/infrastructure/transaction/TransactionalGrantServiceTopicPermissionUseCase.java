package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.GrantServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.port.in.GrantServiceTopicPermissionUseCase;
import com.workflowplatform.core.integration.application.view.ServiceTopicPermissionView;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalGrantServiceTopicPermissionUseCase
    implements GrantServiceTopicPermissionUseCase {
  private final GrantServiceTopicPermissionUseCase delegate;

  public TransactionalGrantServiceTopicPermissionUseCase(GrantServiceTopicPermissionUseCase d) {
    delegate = d;
  }

  @Transactional
  public ServiceTopicPermissionView execute(GrantServiceTopicPermissionCommand c) {
    return delegate.execute(c);
  }
}
