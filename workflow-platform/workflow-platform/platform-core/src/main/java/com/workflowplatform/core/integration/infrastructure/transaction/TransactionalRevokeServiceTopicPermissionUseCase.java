package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.RevokeServiceTopicPermissionCommand;
import com.workflowplatform.core.integration.application.port.in.RevokeServiceTopicPermissionUseCase;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalRevokeServiceTopicPermissionUseCase
    implements RevokeServiceTopicPermissionUseCase {
  private final RevokeServiceTopicPermissionUseCase delegate;

  public TransactionalRevokeServiceTopicPermissionUseCase(RevokeServiceTopicPermissionUseCase d) {
    delegate = d;
  }

  @Transactional
  public void execute(RevokeServiceTopicPermissionCommand c) {
    delegate.execute(c);
  }
}
