package com.workflowplatform.core.processinstance.service;

import com.workflowplatform.core.processinstance.dto.request.BulkTerminatePreviewRequest;
import com.workflowplatform.core.processinstance.dto.request.BulkTerminateRequest;
import com.workflowplatform.core.processinstance.dto.request.MoveTokenRequest;
import com.workflowplatform.core.processinstance.dto.request.StartProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.TerminateProcessInstanceRequest;
import com.workflowplatform.core.processinstance.dto.request.UpdateVariableRequest;
import com.workflowplatform.core.processinstance.dto.response.BulkTerminatePreviewResponse;
import com.workflowplatform.core.processinstance.dto.response.BulkTerminateResultResponse;
import com.workflowplatform.core.processinstance.dto.response.MoveTokenResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.VariableOverrideResponse;
import java.util.UUID;

public interface ProcessInstanceCommandService {

  ProcessInstanceResponse start(UUID environmentId, StartProcessInstanceRequest request);

  ProcessInstanceResponse suspend(UUID environmentId, UUID instanceId, UUID actorId);

  ProcessInstanceResponse resume(UUID environmentId, UUID instanceId, UUID actorId);

  ProcessInstanceResponse terminate(
      UUID environmentId, UUID instanceId, TerminateProcessInstanceRequest request, UUID actorId);

  VariableOverrideResponse updateVariable(
      UUID environmentId, UUID instanceId, UpdateVariableRequest request, UUID actorId);

  MoveTokenResponse moveToken(
      UUID environmentId, UUID instanceId, MoveTokenRequest request, UUID actorId);

  BulkTerminatePreviewResponse previewBulkTerminate(
      UUID environmentId, BulkTerminatePreviewRequest request);

  BulkTerminateResultResponse bulkTerminate(
      UUID environmentId, BulkTerminateRequest request, UUID actorId);
}
