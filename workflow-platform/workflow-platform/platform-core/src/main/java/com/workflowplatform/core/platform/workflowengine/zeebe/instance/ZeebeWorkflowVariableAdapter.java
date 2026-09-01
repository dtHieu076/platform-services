package com.workflowplatform.core.platform.workflowengine.zeebe.instance;

import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import com.workflowplatform.core.platform.workflowengine.zeebe.support.ZeebeEngineSupport;
import com.workflowplatform.core.shared.application.workflowengine.command.SetWorkflowVariablesCommand;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowVariablePort;
import io.camunda.zeebe.client.ZeebeClient;
import java.util.Objects;

public final class ZeebeWorkflowVariableAdapter implements WorkflowVariablePort {
    private final ZeebeClient client;
    private final ZeebeExceptionTranslator exceptions;

    public ZeebeWorkflowVariableAdapter(ZeebeClient client, ZeebeExceptionTranslator exceptions) {
        this.client = Objects.requireNonNull(client, "client");
        this.exceptions = Objects.requireNonNull(exceptions, "exceptions");
    }

    @Override
    public void setVariables(SetWorkflowVariablesCommand command) {
        Objects.requireNonNull(command, "command");
        long scopeKey = command.scope() == null
                ? ZeebeEngineSupport.positiveReference(command.instance().value(), "instance")
                : ZeebeEngineSupport.positiveReference(command.scope().value(), "scope");
        exceptions.execute("set workflow variables", () -> client
                .newSetVariablesCommand(scopeKey)
                .variables(command.variables())
                .send()
                .join());
    }
}
