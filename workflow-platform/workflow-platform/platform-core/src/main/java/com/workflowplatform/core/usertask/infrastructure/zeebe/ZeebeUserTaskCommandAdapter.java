package com.workflowplatform.core.usertask.infrastructure.zeebe;

import com.workflowplatform.core.usertask.application.port.out.ZeebeUserTaskCommandPort;
import io.camunda.zeebe.client.ZeebeClient;
import java.util.Map;

public final class ZeebeUserTaskCommandAdapter implements ZeebeUserTaskCommandPort {

    private final ZeebeClient client;

    public ZeebeUserTaskCommandAdapter(ZeebeClient client) {
        this.client = client;
    }

    @Override
    public void assign(Long zeebeUserTaskKey, String assignee) {
        if (zeebeUserTaskKey != null && assignee != null) {
            client.newSetVariablesCommand(zeebeUserTaskKey)
                    .variables(Map.of("assignee", assignee))
                    .send()
                    .join();
        }
    }

    @Override
    public void claim(Long zeebeUserTaskKey, String assignee) {
        assign(zeebeUserTaskKey, assignee);
    }

    @Override
    public void unclaim(Long zeebeUserTaskKey) {
        if (zeebeUserTaskKey != null) {
            client.newSetVariablesCommand(zeebeUserTaskKey)
                    .variables(Map.of("assignee", ""))
                    .send()
                    .join();
        }
    }

    @Override
    public void complete(Long zeebeUserTaskKey, Map<String, Object> variables, String action) {
        if (zeebeUserTaskKey != null) {
            var command = client.newCompleteCommand(zeebeUserTaskKey);
            if (variables != null && !variables.isEmpty()) {
                command.variables(variables);
            }
            command.send().join();
        }
    }
}