package com.workflowplatform.core.processinstance.service;

import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceDetailRequest;
import com.workflowplatform.core.processinstance.dto.request.GetProcessInstanceTimelineRequest;
import com.workflowplatform.core.processinstance.dto.request.ListProcessInstancesRequest;
import com.workflowplatform.core.processinstance.dto.response.BpmnTargetElementResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceDetailResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceHistoryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstancePageResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceSummaryResponse;
import com.workflowplatform.core.processinstance.dto.response.ProcessInstanceTimelineResponse;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import java.util.List;
import java.util.UUID;

public interface ProcessInstanceQueryService {

  ProcessInstancePageResponse list(
      UUID environmentId, ListProcessInstancesRequest request, ActorPrincipal actor);

  ProcessInstanceResponse getById(UUID environmentId, UUID instanceId);

  ProcessInstanceDetailResponse detail(
      UUID environmentId,
      UUID instanceId,
      GetProcessInstanceDetailRequest request,
      ActorPrincipal actor);

  ProcessInstanceSummaryResponse summary(UUID environmentId, UUID instanceId, ActorPrincipal actor);

  ProcessInstanceHistoryResponse history(UUID environmentId, UUID instanceId, ActorPrincipal actor);

  List<BpmnTargetElementResponse> targetElements(UUID environmentId, UUID instanceId);

  String streamBpmn(UUID environmentId, UUID instanceId, ActorPrincipal actor);
}
