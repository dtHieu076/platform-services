package com.workflow_platform.core.processinstance;

import com.workflow_platform.core.processinstance.dto.*;
import java.util.List;
import java.util.UUID;

public interface ProcessInstanceService {
    ProcessInstanceResponse start(StartProcessInstanceRequest dto);
    List<ProcessInstanceResponse> list(List<String> status, UUID processDefinitionId, String businessKey);
    ProcessInstanceDetailResponse getById(UUID id, boolean includeVariables, boolean includeActiveTasks);
    ProcessInstanceResponse suspend(UUID id);
    ProcessInstanceResponse resume(UUID id);
    void terminate(UUID id, String reason);
    ProcessInstanceHistoryResponse getHistory(UUID id);
    Object updateVariable(UUID id, UpdateVariableRequest request);
    Object moveToken(UUID id, MoveTokenRequest request);
}