package com.yourplatform.core.processinstance;

import com.yourplatform.core.common.response.PageResponse;
import com.yourplatform.core.processinstance.dto.MoveTokenRequest;
import com.yourplatform.core.processinstance.dto.ProcessInstanceDetailResponse;
import com.yourplatform.core.processinstance.dto.ProcessInstanceHistoryResponse;
import com.yourplatform.core.processinstance.dto.ProcessInstanceListItemResponse;
import com.yourplatform.core.processinstance.dto.ProcessInstanceResponse;
import com.yourplatform.core.processinstance.dto.StartProcessInstanceRequest;
import com.yourplatform.core.processinstance.dto.TerminateProcessInstanceRequest;
import com.yourplatform.core.processinstance.dto.UpdateVariableRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Service contract for Process Instance use cases (UC-13 -> UC-23).
 * Implementation dispatches Zeebe gRPC commands (Create/Cancel/SetVariables/
 * ModifyProcessInstance) and reads current state from Platform DB shadow tables.
 */
public interface ProcessInstanceService {

    // UC-13 / UC-14: start a new process instance (user, satellite service or external system)
    ProcessInstanceResponse start(String environment, StartProcessInstanceRequest request);

    // UC-15: list process instances with filters, scoped to caller's teams
    PageResponse<ProcessInstanceListItemResponse> list(String environment, Integer page, Integer pageSize,
                                                         List<String> status, UUID processDefinitionId,
                                                         String processKey, String businessKey,
                                                         UUID startedByServiceId, OffsetDateTime startedAfter,
                                                         OffsetDateTime startedBefore, Boolean hasIncident,
                                                         String sortBy, String sortDir);

    // UC-16: get process instance detail from Platform DB shadow records
    ProcessInstanceDetailResponse getById(String environment, UUID id, Boolean includeVariables, Boolean includeActiveElements);

    // UC-17: soft-suspend an instance at platform level (no Zeebe call)
    ProcessInstanceResponse suspend(String environment, UUID id);

    // UC-18: resume a previously suspended instance
    ProcessInstanceResponse resume(String environment, UUID id);

    // UC-19: terminate an instance via Zeebe CancelProcessInstanceCommand
    ProcessInstanceResponse terminate(String environment, UUID id, TerminateProcessInstanceRequest request);

    // UC-20: get the full execution history (elements, variables, incidents, admin actions)
    ProcessInstanceHistoryResponse getHistory(String environment, UUID id);

    // UC-21: override a variable of a running/suspended instance (requires confirm=true)
    Map<String, Object> updateVariable(String environment, UUID id, UpdateVariableRequest request);

    // UC-22: manually move the execution token to another element (requires confirm=true)
    Map<String, Object> moveToken(String environment, UUID id, MoveTokenRequest request);
}
