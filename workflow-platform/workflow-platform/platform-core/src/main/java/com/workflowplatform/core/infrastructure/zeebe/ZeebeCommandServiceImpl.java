package com.workflowplatform.core.infrastructure.zeebe;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ActivateJobsResponse;
import io.camunda.zeebe.client.api.response.DeploymentEvent;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import io.camunda.zeebe.client.api.response.Topology;
import com.workflowplatform.core.common.exception.BusinessException;
import com.workflowplatform.core.common.exception.ErrorCode;
import com.workflowplatform.core.infrastructure.zeebe.dto.ActivatedJobResult;
import com.workflowplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.workflowplatform.core.infrastructure.zeebe.dto.DeployedProcessResult;
import com.workflowplatform.core.infrastructure.zeebe.dto.TopologyResult;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import io.camunda.zeebe.client.api.command.MigrationPlan;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import io.camunda.zeebe.client.api.response.PublishMessageResponse;
import io.camunda.zeebe.client.api.response.BroadcastSignalResponse;

/**
 * Default implementation of {@link ZeebeCommandService}.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ZeebeCommandServiceImpl implements ZeebeCommandService {

    private static final Duration COMMAND_TIMEOUT = Duration.ofSeconds(10);

    private final ZeebeClient zeebeClient;

    @Override
    public DeployResult deployResource(byte[] content, String resourceName) {
        try {
            // Step 1: Dispatch DeployResourceCommand
            DeploymentEvent event = zeebeClient.newDeployResourceCommand()
                    .addResourceBytes(content, resourceName)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);

            // Step 2: Map deployed processes into the platform DTO
            List<DeployedProcessResult> processes = event.getProcesses().stream()
                    .map(p -> new DeployedProcessResult(p.getBpmnProcessId(), p.getVersion(),
                            p.getProcessDefinitionKey()))
                    .collect(Collectors.toList());

            return new DeployResult(event.getKey(), processes);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public long createProcessInstance(long processDefinitionKey, Map<String, Object> variables) {
        try {
            // Step 1: Dispatch CreateProcessInstanceCommand with JSON-plain variables
            ProcessInstanceEvent event = zeebeClient.newCreateInstanceCommand()
                    .processDefinitionKey(processDefinitionKey)
                    .variables(variables)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            return event.getProcessInstanceKey();
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void cancelProcessInstance(long processInstanceKey) {
        try {
            // Step 1: Dispatch CancelProcessInstanceCommand
            zeebeClient.newCancelInstanceCommand(processInstanceKey).send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public List<ActivatedJobResult> activateJobs(String jobType, int maxJobsToActivate, String workerName,
            Duration timeout) {
        try {
            // Step 1: Dispatch ActivateJobsCommand với requestTimeout cực ngắn
            ActivateJobsResponse response = zeebeClient.newActivateJobsCommand()
                    .jobType(jobType)
                    .maxJobsToActivate(maxJobsToActivate)
                    .workerName(workerName)
                    .timeout(timeout)
                    .requestTimeout(Duration.ofMillis(200))
                    .send()
                    .get(5, TimeUnit.SECONDS);

            // Step 2: Map each activated job into the platform DTO
            return response.getJobs().stream()
                    .map(job -> new ActivatedJobResult(
                            job.getKey(), job.getType(), job.getProcessInstanceKey(), job.getBpmnProcessId(),
                            job.getElementId(), job.getElementId(), job.getElementInstanceKey(),
                            job.getVariablesAsMap(), Instant.ofEpochMilli(job.getDeadline()), job.getRetries()))
                    .collect(Collectors.toList());
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void completeJob(long jobKey, Map<String, Object> variables) {
        try {
            // Step 1: Dispatch CompleteJobCommand with JSON-plain output variables
            zeebeClient.newCompleteCommand(jobKey)
                    .variables(variables == null ? Map.of() : variables)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void failJob(long jobKey, int retries, Duration retryBackoff, String errorMessage) {
        try {
            // Step 1: Dispatch FailJobCommand with native retryBackOff
            var command = zeebeClient.newFailCommand(jobKey)
                    .retries(retries)
                    .errorMessage(errorMessage);
            if (retryBackoff != null) {
                command = command.retryBackoff(retryBackoff);
            }
            command.send().get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void throwBpmnError(long jobKey, String errorCode, String errorMessage, Map<String, Object> variables) {
        try {
            // Step 1: Dispatch ThrowErrorCommand with a business error code
            zeebeClient.newThrowErrorCommand(jobKey)
                    .errorCode(errorCode)
                    .errorMessage(errorMessage)
                    .variables(variables == null ? Map.of() : variables)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void updateJobTimeout(long jobKey, Duration timeout) {
        try {
            // Step 1: Dispatch UpdateTimeoutCommand to renew the job lock duration
            zeebeClient.newUpdateTimeoutCommand(jobKey)
                    .timeout(timeout)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void updateJobRetries(long jobKey, int retries) {
        try {
            // Step 1: Dispatch UpdateRetriesCommand
            zeebeClient.newUpdateRetriesCommand(jobKey)
                    .retries(retries)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void resolveIncident(long incidentKey) {
        try {
            // Step 1: Dispatch ResolveIncidentCommand for non-job-linked incidents
            zeebeClient.newResolveIncidentCommand(incidentKey).send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void modifyProcessInstance(long processInstanceKey, String targetElementId,
            Long terminateElementInstanceKey) {
        try {
            // Step 1: Build the ModifyProcessInstanceCommand activating the target element
            var step = zeebeClient.newModifyProcessInstanceCommand(processInstanceKey)
                    .activateElement(targetElementId);

            // Step 2: Optionally terminate the source element instance in the same command
            if (terminateElementInstanceKey != null) {
                step.and().terminateElement(terminateElementInstanceKey).send()
                        .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            } else {
                step.send().get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            }
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void migrateProcessInstance(long processInstanceKey, long targetProcessDefinitionKey,
            Map<String, String> mappingInstructions) {
        try {
            // Step 1: Initialize the migration plan builder with the target process
            // definition key
            var builder = MigrationPlan.newBuilder()
                    .withTargetProcessDefinitionKey(targetProcessDefinitionKey);

            // Step 2: Dynamically add mapping instructions for each BPMN element in the map
            // payload
            for (Map.Entry<String, String> mapping : mappingInstructions.entrySet()) {
                builder = builder.addMappingInstruction(mapping.getKey(), mapping.getValue());
            }

            // Step 3: Explicitly cast the builder to MigrationPlanBuilderFinalStep to
            // resolve build() method in all JDK versions
            MigrationPlan migrationPlan = ((MigrationPlan.MigrationPlanBuilderFinalStep) builder).build();

            // Step 4: Dispatch the complete migration plan command to the Zeebe broker
            zeebeClient.newMigrateProcessInstanceCommand(processInstanceKey)
                    .migrationPlan(migrationPlan)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void setVariables(long scopeKey, Map<String, Object> variables, boolean local) {
        try {
            // Step 1: Dispatch SetVariablesCommand with variables scope key
            zeebeClient.newSetVariablesCommand(scopeKey)
                    .variables(variables)
                    .local(local)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public TopologyResult checkTopology() {
        // Step 1: Measure latency around a TopologyCommand call
        long start = System.currentTimeMillis();
        try {
            Topology topology = zeebeClient.newTopologyRequest().send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            long latency = System.currentTimeMillis() - start;
            log.debug("Zeebe topology check succeeded, {} brokers", topology.getBrokers().size());
            return new TopologyResult(true, latency, null);
        } catch (Exception ex) {
            long latency = System.currentTimeMillis() - start;
            log.warn("Zeebe topology check failed", ex);
            return new TopologyResult(false, latency, ex.getMessage());
        }
    }

    @Override
    public void assignUserTask(long userTaskKey, String assignee, boolean allowOverride, String action) {
        // Step 1: Build the native assign command (equivalent to C8 User Task lifecycle
        // specifications).
        var command = zeebeClient.newUserTaskAssignCommand(userTaskKey)
                .assignee(assignee)
                .allowOverride(allowOverride);

        // Step 2: Dynamically bind audit action tracking parameter when present.
        if (action != null && !action.isBlank()) {
            command = command.action(action);
        }

        // Step 3: Dispatch synchronously over gRPC, translating exceptions.
        try {
            command.send().get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void unassignUserTask(long userTaskKey, String action) {
        // Step 1: Trigger native assign command with an empty string assignee to
        // simulate unclaim.
        assignUserTask(userTaskKey, "", true, action);
    }

    @Override
    public void completeUserTask(long userTaskKey, Map<String, Object> variables, String action) {
        // Step 1: Initialize the native UserTaskComplete command.
        var command = zeebeClient.newUserTaskCompleteCommand(userTaskKey);

        // Step 2: Apply submitted variables and trace action parameters when present.
        if (variables != null && !variables.isEmpty()) {
            command = command.variables(variables);
        }
        if (action != null && !action.isBlank()) {
            command = command.action(action);
        }

        // Step 3: Dispatch synchronously over gRPC, translating exceptions.
        try {
            command.send().get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    private BusinessException translate(Exception ex) {
        Throwable cause = ex instanceof ExecutionException ? ex.getCause() : ex;
        if (cause instanceof TimeoutException) {
            return BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, "Zeebe command timed out");
        }
        if (cause instanceof StatusRuntimeException grpcEx) {
            return switch (grpcEx.getStatus().getCode()) {
                case NOT_FOUND -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, grpcEx.getStatus().getDescription());
                case FAILED_PRECONDITION ->
                    BusinessException.of(ErrorCode.JOB_DEADLINE_EXCEEDED, grpcEx.getStatus().getDescription());
                case PERMISSION_DENIED ->
                    BusinessException.of(ErrorCode.JOB_LOCKED_BY_OTHER, grpcEx.getStatus().getDescription());
                case UNAVAILABLE, DEADLINE_EXCEEDED ->
                    BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, "Zeebe Gateway unavailable");
                default -> BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, grpcEx.getStatus().getDescription());
            };
        }
        return BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE,
                "Unexpected Zeebe engine error: " + cause.getMessage());
    }

    @Override
    public long publishMessage(String name,
            String correlationKey,
            Map<String, Object> variables,
            Duration timeToLive,
            String messageId) {
        try {
            // Step 1: Build the PublishMessageCommand with required fields
            var command = zeebeClient.newPublishMessageCommand()
                    .messageName(name)
                    .correlationKey(correlationKey == null ? "" : correlationKey);

            // Step 2: Apply optional fields when provided
            if (variables != null && !variables.isEmpty()) {
                command = command.variables(variables);
            }
            if (timeToLive != null) {
                command = command.timeToLive(timeToLive);
            }
            if (messageId != null && !messageId.isBlank()) {
                command = command.messageId(messageId);
            }

            // Step 3: Send synchronously and return the message key
            PublishMessageResponse response = command.send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            return response.getMessageKey();

        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public long broadcastSignal(String name, Map<String, Object> variables) {
        try {
            // Step 1: Build the BroadcastSignalCommand with required fields
            var command = zeebeClient.newBroadcastSignalCommand()
                    .signalName(name);

            // Step 2: Apply variables when provided
            if (variables != null && !variables.isEmpty()) {
                command = command.variables(variables);
            }

            // Step 3: Dispatch synchronously and return the signal key
            BroadcastSignalResponse response = command.send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
            return response.getKey();

        } catch (Exception ex) {
            throw translate(ex);
        }
    }
}