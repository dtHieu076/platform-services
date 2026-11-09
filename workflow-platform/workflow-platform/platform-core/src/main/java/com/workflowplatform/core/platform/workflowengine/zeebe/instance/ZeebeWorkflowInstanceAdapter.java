package com.workflowplatform.core.platform.workflowengine.zeebe.instance;

import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import com.workflowplatform.core.platform.workflowengine.zeebe.support.ZeebeEngineSupport;
import com.workflowplatform.core.shared.workflowengine.command.ModifyWorkflowInstanceCommand;
import com.workflowplatform.core.shared.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.workflowengine.model.WorkflowInstanceReference;
import com.workflowplatform.core.shared.workflowengine.port.WorkflowInstanceCommandPort;
import com.workflowplatform.core.shared.workflowengine.result.WorkflowStartResult;
import io.camunda.zeebe.client.ZeebeClient;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public final class ZeebeWorkflowInstanceAdapter implements WorkflowInstanceCommandPort {
    private final ZeebeClient client;
    private final ZeebeExceptionTranslator exceptions;

    public ZeebeWorkflowInstanceAdapter(ZeebeClient client, ZeebeExceptionTranslator exceptions) {
        this.client = Objects.requireNonNull(client, "client");
        this.exceptions = Objects.requireNonNull(exceptions, "exceptions");
    }

    @Override
    public WorkflowStartResult start(StartWorkflowCommand command) {
        Objects.requireNonNull(command, "command");
        return exceptions.execute(
                "start workflow",
                () -> {
                    var variables = new HashMap<>(command.variables());
                    if (command.businessKey() != null) {
                        variables.put("businessKey", command.businessKey());
                    }
                    var create = client.newCreateInstanceCommand().bpmnProcessId(command.processId());
                    var versioned = command.version() == null
                            ? create.latestVersion()
                            : create.version(command.version());
                    long instanceKey = versioned.variables(variables).send().join().getProcessInstanceKey();
                    return new WorkflowStartResult(
                            new WorkflowInstanceReference(Long.toString(instanceKey)), null);
                });
    }

    @Override
            public void cancel(WorkflowInstanceReference instance) {
        Objects.requireNonNull(instance, "instance");
        exceptions.execute(
                "cancel workflow",
                () -> client
                        .newCancelInstanceCommand(
                                ZeebeEngineSupport.positiveReference(instance.value(), "instance"))
                        .send()
                        .join());
    }

    @Override
            public void modify(ModifyWorkflowInstanceCommand command) {
        Objects.requireNonNull(command, "command");
        exceptions.execute(
                "modify workflow",
                () -> client
                        .newModifyProcessInstanceCommand(
                                ZeebeEngineSupport.positiveReference(command.instance().value(), "instance"))
                        .terminateElement(
                                ZeebeEngineSupport.positiveReference(
                                        command.elementToTerminate().value(), "elementToTerminate"))
                        .and()
                        .activateElement(command.elementIdToActivate())
                        .send()
                        .join());
    }

    @Override
    public void setVariable(
            WorkflowInstanceReference instance,
            String variableName,
            Object value,
            Long scopeElementInstanceKey) {

        Objects.requireNonNull(instance, "instance");
        if (variableName == null || variableName.isBlank()) {
            throw new IllegalArgumentException("variableName must not be blank");
        }
        if (value == null) {
            throw new IllegalArgumentException(
                    "value must not be null; send an explicit value to clear a variable");
        }

        exceptions.execute(
                "set workflow variable",
                () -> {
                    // Scope key: nếu có elementInstanceKey thì dùng nó, ngược lại dùng process instance key.
                    long scopeKey = (scopeElementInstanceKey != null && scopeElementInstanceKey > 0)
                            ? scopeElementInstanceKey
                            : ZeebeEngineSupport.positiveReference(instance.value(), "instance");

                    return client
                            .newSetVariablesCommand(scopeKey)
                            .variables(Map.of(variableName, value))
                            // .local(true)  // tuỳ chọn: chỉ ghi vào scope này, không lan ra parent scope
                            .send()
                            .join();
                });
    }
}
