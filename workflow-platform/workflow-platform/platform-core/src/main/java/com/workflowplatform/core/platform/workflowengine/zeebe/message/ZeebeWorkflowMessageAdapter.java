package com.workflowplatform.core.platform.workflowengine.zeebe.message;

import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import com.workflowplatform.core.shared.application.workflowengine.command.BroadcastWorkflowSignalCommand;
import com.workflowplatform.core.shared.application.workflowengine.command.PublishWorkflowMessageCommand;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowMessagePort;
import com.workflowplatform.core.shared.application.workflowengine.result.WorkflowMessageResult;
import io.camunda.zeebe.client.ZeebeClient;
import java.util.Objects;

public final class ZeebeWorkflowMessageAdapter implements WorkflowMessagePort {
    private final ZeebeClient client;
    private final ZeebeExceptionTranslator exceptions;

    public ZeebeWorkflowMessageAdapter(ZeebeClient client, ZeebeExceptionTranslator exceptions) {
        this.client = Objects.requireNonNull(client, "client");
        this.exceptions = Objects.requireNonNull(exceptions, "exceptions");
    }

    @Override
    public WorkflowMessageResult publish(PublishWorkflowMessageCommand command) {
        Objects.requireNonNull(command, "command");
        return exceptions.execute("publish workflow message", () -> {
            var publish = client.newPublishMessageCommand()
                    .messageName(command.name())
                    .correlationKey(command.correlationKey());
            if (command.messageId() != null) {
                publish = publish.messageId(command.messageId());
            }
            if (command.timeToLive() != null) {
                publish = publish.timeToLive(command.timeToLive());
            }
            publish.variables(command.variables()).send().join();
            return new WorkflowMessageResult(command.messageId());
        });
    }

    @Override
    public void broadcast(BroadcastWorkflowSignalCommand command) {
        Objects.requireNonNull(command, "command");
        exceptions.execute("broadcast workflow signal", () -> client
                .newBroadcastSignalCommand()
                .signalName(command.name())
                .variables(command.variables())
                .send()
                .join());
    }
}
