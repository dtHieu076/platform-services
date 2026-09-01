package com.workflowplatform.core.processinstance.application.port.in;

import com.workflowplatform.core.processinstance.application.query.ListBpmnTargetElementsQuery;

public interface ListBpmnTargetElementsUseCase {
    java.util.List<com.workflowplatform.core.processinstance.application.view.BpmnTargetElementView> execute(ListBpmnTargetElementsQuery input);
}
