package com.workflowplatform.core.platform.workflowengine.zeebe.capability;

import com.workflowplatform.core.platform.workflowengine.zeebe.support.ZeebeEngineSupport;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineCapabilities;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineCapability;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineDescriptor;
import com.workflowplatform.core.shared.application.workflowengine.port.WorkflowEnginePort;
import io.camunda.zeebe.client.ZeebeClient;
import java.util.Objects;

public final class ZeebeWorkflowEngineAdapter implements WorkflowEnginePort {
    private final WorkflowEngineDescriptor descriptor;
    private final WorkflowEngineCapabilities capabilities;

    public ZeebeWorkflowEngineAdapter() {
        this.descriptor = new WorkflowEngineDescriptor(
                ZeebeEngineSupport.ENGINE_ID,
                "Zeebe",
                implementationVersion());
        this.capabilities = WorkflowEngineCapabilities.of(
                WorkflowEngineCapability.PROCESS_DEPLOYMENT,
                WorkflowEngineCapability.PROCESS_START,
                WorkflowEngineCapability.PROCESS_CANCELLATION,
                WorkflowEngineCapability.VARIABLE_UPDATE,
                WorkflowEngineCapability.MESSAGE_CORRELATION,
                WorkflowEngineCapability.BROADCAST_SIGNAL,
                WorkflowEngineCapability.PROCESS_INSTANCE_MODIFICATION);
    }

    @Override
    public WorkflowEngineDescriptor descriptor() {
        return descriptor;
    }

    @Override
    public WorkflowEngineCapabilities capabilities() {
        return capabilities;
    }

    private String implementationVersion() {
        Package clientPackage = Objects.requireNonNull(ZeebeClient.class.getPackage(), "ZeebeClient package");
        String version = clientPackage.getImplementationVersion();
        return version == null || version.isBlank() ? "unknown" : version;
    }
}
