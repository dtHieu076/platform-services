package com.workflowplatform.core.processinstance.integration.adapter;

import com.workflowplatform.core.processinstance.integration.port.ZeebeProcessInstanceCommandPort;
import com.workflowplatform.core.shared.workflowengine.command.StartWorkflowCommand;
import com.workflowplatform.core.shared.workflowengine.model.WorkflowInstanceReference;
import com.workflowplatform.core.shared.workflowengine.port.WorkflowInstanceCommandPort;

import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ZeebeProcessInstanceCommandAdapter implements ZeebeProcessInstanceCommandPort {

    private final WorkflowInstanceCommandPort workflowInstanceCommandPort;

    @Override
    public StartResult start(String processKey, Map<String, Object> variables, String businessKey) {
        var result = workflowInstanceCommandPort.start(
                new StartWorkflowCommand(
                        processKey,
                        null, // version null → Zeebe chọn latest
                        businessKey,
                        variables));

        return new StartResult(Long.parseLong(result.instance().value()));
    }

    @Override
    public void cancel(Long zeebeProcessInstanceKey) {
        if (zeebeProcessInstanceKey == null || zeebeProcessInstanceKey <= 0) {
            throw new IllegalArgumentException("zeebeProcessInstanceKey must be positive");
        }
        workflowInstanceCommandPort.cancel(
                new WorkflowInstanceReference(Long.toString(zeebeProcessInstanceKey)));
    }

    @Override
    public void setVariable(
            Long zeebeProcessInstanceKey,
            String variableName,
            Object value,
            Long scopeElementInstanceKey) {

        if (zeebeProcessInstanceKey == null || zeebeProcessInstanceKey <= 0) {
            throw new IllegalArgumentException("zeebeProcessInstanceKey must be positive");
        }
        if (variableName == null || variableName.isBlank()) {
            throw new IllegalArgumentException("variableName must not be blank");
        }

        log.info(
                "process_instance_set_variable piKey={} var={} scope={}",
                zeebeProcessInstanceKey,
                variableName,
                scopeElementInstanceKey);

        workflowInstanceCommandPort.setVariable(
                new WorkflowInstanceReference(Long.toString(zeebeProcessInstanceKey)),
                variableName,
                value,
                scopeElementInstanceKey);
    }
}