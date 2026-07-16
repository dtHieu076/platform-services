package com.yourplatform.core.infrastructure.zeebe;

import com.yourplatform.core.infrastructure.zeebe.dto.ActivatedJobResult;
import com.yourplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.yourplatform.core.infrastructure.zeebe.dto.TopologyResult;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Single choke point for every outbound Zeebe gRPC command (see API spec
 * section 9.3 mapping table and ARCHITECTURE.md section 4). Feature services
 * MUST call this interface instead of touching the Zeebe client directly.
 */
public interface ZeebeCommandService {

    // Deploy a BPMN resource — UC-01/UC-04
    DeployResult deployResource(byte[] content, String resourceName);

    // Create a process instance — UC-13/UC-14/UC-66/UC-67
    long createProcessInstance(long processDefinitionKey, Map<String, Object> variables);

    // Cancel (terminate) a process instance — UC-19
    void cancelProcessInstance(long processInstanceKey);

    // Activate jobs for a single job type — UC-60 (called once per topic, Zeebe has
    // no multi-type fetch)
    List<ActivatedJobResult> activateJobs(String jobType, int maxJobsToActivate, String workerName, Duration timeout);

    // Complete a job with output variables — UC-61
    void completeJob(long jobKey, Map<String, Object> variables);

    // Fail a job with a technical error and optional native retry backoff — UC-62
    void failJob(long jobKey, int retries, Duration retryBackoff, String errorMessage);

    // Throw a business BPMN error — UC-63
    void throwBpmnError(long jobKey, String errorCode, String errorMessage, Map<String, Object> variables);

    // Extend a job's lock deadline — UC-64
    void updateJobTimeout(long jobKey, Duration timeout);

    // Reset a job's retry counter, used to auto-resolve job-linked incidents —
    // UC-27 branch A
    void updateJobRetries(long jobKey, int retries);

    // Resolve a non-job-linked incident after its root cause has been fixed — UC-27
    // branch B
    void resolveIncident(long incidentKey);

    // Manually move the execution token to another element — UC-22
    void modifyProcessInstance(long processInstanceKey, String targetElementId, Long terminateElementInstanceKey);

    // Migrate a single instance to a target process definition version — UC-10
    void migrateProcessInstance(long processInstanceKey, long targetProcessDefinitionKey,
            Map<String, String> mappingInstructions);

    // Set (override) variables at a given scope — UC-21
    void setVariables(long scopeKey, Map<String, Object> variables, boolean local);

    // Check Zeebe Gateway connectivity — UC-39/UC-41
    TopologyResult checkTopology();

    long publishMessage(String name,
            String correlationKey,
            Map<String, Object> variables,
            Duration timeToLive,
            String messageId);

    long broadcastSignal(String name, Map<String, Object> variables);
}
