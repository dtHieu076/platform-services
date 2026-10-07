package com.workflowplatform.core.integration.infrastructure.transaction;

import com.workflowplatform.core.integration.application.command.ReplaceServiceProcessPermissionsCommand;
import com.workflowplatform.core.integration.application.port.in.ReplaceServiceProcessPermissionsUseCase;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalReplaceServiceProcessPermissionsUseCase
    implements ReplaceServiceProcessPermissionsUseCase {
  private final ReplaceServiceProcessPermissionsUseCase delegate;

  public TransactionalReplaceServiceProcessPermissionsUseCase(
      ReplaceServiceProcessPermissionsUseCase delegate) {
    this.delegate = delegate;
  }

  @Override
  @Transactional
  public List execute(ReplaceServiceProcessPermissionsCommand input) {
    return delegate.execute(input);
  }
}
