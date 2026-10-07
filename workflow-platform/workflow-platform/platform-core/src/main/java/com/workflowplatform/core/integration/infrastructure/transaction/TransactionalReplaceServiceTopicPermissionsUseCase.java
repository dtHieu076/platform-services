package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.ReplaceServiceTopicPermissionsCommand;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceTopicPermissionsUseCase;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalReplaceServiceTopicPermissionsUseCase
    implements ReplaceServiceTopicPermissionsUseCase {
  private final ReplaceServiceTopicPermissionsUseCase delegate;

  public TransactionalReplaceServiceTopicPermissionsUseCase(
      ReplaceServiceTopicPermissionsUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional
  public List execute(ReplaceServiceTopicPermissionsCommand input) {
    return delegate.execute(input);
  }
}
