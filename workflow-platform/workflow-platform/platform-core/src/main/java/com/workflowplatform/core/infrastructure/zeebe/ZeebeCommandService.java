package com.workflowplatform.core.infrastructure.zeebe;

import com.workflowplatform.core.infrastructure.zeebe.dto.ActivatedJobResult;
import com.workflowplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.workflowplatform.core.infrastructure.zeebe.dto.TopologyResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;

public interface ZeebeCommandService {

    DeployResult deployResource(byte[] content, String resourceName);

    long createProcessInstance(long processDefinitionKey, Map<String, Object> variables);

    void cancelProcessInstance(long processInstanceKey);

    List<ActivatedJobResult> activateJobs(String jobType, int maxJobsToActivate, String workerName, Duration timeout);

    void completeJob(long jobKey, Map<String, Object> variables);

    void failJob(long jobKey, int retries, Duration retryBackoff, String errorMessage);

    void throwBpmnError(long jobKey, String errorCode, String errorMessage, Map<String, Object> variables);

    void updateJobTimeout(long jobKey, Duration timeout);

    void updateJobRetries(long jobKey, int retries);

    void resolveIncident(long incidentKey);

    void modifyProcessInstance(long processInstanceKey, String targetElementId, Long terminateElementInstanceKey);

    void migrateProcessInstance(long processInstanceKey, long targetProcessDefinitionKey,
                    Map<String, String> mappingInstructions);

    void setVariables(long scopeKey, Map<String, Object> variables, boolean local);

    TopologyResult checkTopology();

    long publishMessage(String name, String correlationKey, Map<String, Object> variables, Duration timeToLive,
                    String messageId);

    long broadcastSignal(String name, Map<String, Object> variables);

    void assignUserTask(long userTaskKey, String assignee, boolean allowOverride, String action);

    void unassignUserTask(long userTaskKey, String action);

    void completeUserTask(long userTaskKey, Map<String, Object> variables, String action);
}