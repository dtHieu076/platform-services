package com.workflowplatform.core.processinstance.infrastructure.transaction;

import com.workflowplatform.core.processinstance.application.port.in.StreamProcessInstanceBpmnUseCase;
import com.workflowplatform.core.processinstance.application.query.StreamProcessInstanceBpmnQuery;
import java.util.Objects;
import org.springframework.transaction.annotation.Transactional;

public class TransactionalStreamProcessInstanceBpmnUseCase
    implements StreamProcessInstanceBpmnUseCase {

  private final StreamProcessInstanceBpmnUseCase delegate;

  public TransactionalStreamProcessInstanceBpmnUseCase(StreamProcessInstanceBpmnUseCase delegate) {
    this.delegate = Objects.requireNonNull(delegate, "delegate");
  }

  @Override
  @Transactional(readOnly = true)
  public String execute(StreamProcessInstanceBpmnQuery input) {
    return delegate.execute(Objects.requireNonNull(input, "input"));
  }
}
