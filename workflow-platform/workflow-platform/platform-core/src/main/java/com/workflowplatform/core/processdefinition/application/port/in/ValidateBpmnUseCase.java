package com.workflowplatform.core.processdefinition.application.port.in;

import com.workflowplatform.core.processdefinition.application.command.ValidateBpmnCommand;
import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;

/**
 * Inbound Port: Hợp đồng Use Case cho hành động kiểm tra BPMN.
 */
public interface ValidateBpmnUseCase {
    ValidateBpmnView execute(ValidateBpmnCommand input);
}