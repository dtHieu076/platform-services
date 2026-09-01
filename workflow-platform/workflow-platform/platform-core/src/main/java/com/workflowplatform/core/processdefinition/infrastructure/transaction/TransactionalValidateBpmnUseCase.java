package com.workflowplatform.core.processdefinition.infrastructure.transaction;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.port.in.ValidateBpmnUseCase;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalValidateBpmnUseCase implements ValidateBpmnUseCase {

    private final ValidateBpmnUseCase delegate;

    public TransactionalValidateBpmnUseCase(ValidateBpmnUseCase delegate) {
        this.delegate = delegate;
    }

    @Transactional
    public ValidateBpmnView execute(ValidateBpmnCommand input) {
        return delegate.execute(input);
    }
}