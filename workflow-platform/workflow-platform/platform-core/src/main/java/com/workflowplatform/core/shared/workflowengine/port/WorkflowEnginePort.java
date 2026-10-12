package com.workflowplatform.core.shared.workflowengine.port;

import com.workflowplatform.core.shared.workflowengine.model.WorkflowEngineCapabilities;
import com.workflowplatform.core.shared.workflowengine.model.WorkflowEngineDescriptor;

public interface WorkflowEnginePort {
    WorkflowEngineDescriptor descriptor();
    WorkflowEngineCapabilities capabilities();
}
