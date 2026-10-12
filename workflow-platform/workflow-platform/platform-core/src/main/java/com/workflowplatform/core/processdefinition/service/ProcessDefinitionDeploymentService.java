package com.workflowplatform.core.processdefinition.service;

import com.workflowplatform.core.processdefinition.dto.request.DeployProcessDefinitionRequest;
import com.workflowplatform.core.processdefinition.dto.request.ValidateBpmnRequest;
import com.workflowplatform.core.processdefinition.dto.response.ProcessDefinitionDetailResponse;
import com.workflowplatform.core.processdefinition.dto.response.ValidateBpmnResponse;
import java.util.UUID;

public interface ProcessDefinitionDeploymentService {

  ProcessDefinitionDetailResponse deploy(
      UUID environmentId,
      String bpmnContent,
      String fileName,
      DeployProcessDefinitionRequest request,
      UUID actorId);

  ValidateBpmnResponse validate(ValidateBpmnRequest request, UUID actorId);
}
