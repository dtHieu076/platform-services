package com.workflowplatform.core.processdefinition.application.port.out;

import com.workflowplatform.core.processdefinition.application.view.ValidateBpmnView;

/**
 * Outbound Port: Contract for validating XML syntax, BPMN schema, Service Task & FEEL expression.
 */
public interface BpmnValidatorPort {
    ValidateBpmnView validate(String bpmnContent);
}