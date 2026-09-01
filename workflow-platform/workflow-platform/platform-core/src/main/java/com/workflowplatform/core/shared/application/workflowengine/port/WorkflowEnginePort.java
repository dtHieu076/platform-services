package com.workflowplatform.core.shared.application.workflowengine.port;

import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineCapabilities;
import com.workflowplatform.core.shared.application.workflowengine.model.WorkflowEngineDescriptor;

public interface WorkflowEnginePort {
    WorkflowEngineDescriptor descriptor();
    WorkflowEngineCapabilities capabilities();
}
