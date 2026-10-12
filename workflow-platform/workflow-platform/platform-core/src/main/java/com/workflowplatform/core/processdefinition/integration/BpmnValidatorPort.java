package com.workflowplatform.core.processdefinition.integration;

import com.workflowplatform.core.processdefinition.dto.response.ValidateBpmnResponse;

public interface BpmnValidatorPort {

  ValidateBpmnResponse validate(String bpmnContent);
}
