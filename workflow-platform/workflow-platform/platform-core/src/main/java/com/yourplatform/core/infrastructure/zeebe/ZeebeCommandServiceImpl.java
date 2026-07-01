package com.yourplatform.core.infrastructure.zeebe;

import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.response.ActivateJobsResponse;
import io.camunda.zeebe.client.api.response.DeploymentEvent;
import io.camunda.zeebe.client.api.response.ProcessInstanceEvent;
import io.camunda.zeebe.client.api.response.Topology;
import com.yourplatform.core.common.exception.BusinessException;
import com.yourplatform.core.common.exception.ErrorCode;
import com.yourplatform.core.infrastructure.zeebe.dto.ActivatedJobResult;
import com.yourplatform.core.infrastructure.zeebe.dto.DeployResult;
import com.yourplatform.core.infrastructure.zeebe.dto.DeployedProcessResult;
import com.yourplatform.core.infrastructure.zeebe.dto.TopologyResult;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * Default implementation of {@link ZeebeCommandService}. Every method wraps
 * exactly one gRPC command from API spec section 9.3 and translates gRPC
 * failures into {@link BusinessException}s with the matching ErrorCode.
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
            // Step 1: dispatch DeployResourceCommand
            DeploymentEvent event = zeebeClient.newDeployResourceCommand()
                    .addResourceBytes(content, resourceName)
                    .send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);

            // Step 2: map deployed processes into the platform DTO
            List<DeployedProcessResult> processes = event.getProcesses().stream()
                    .map(p -> new DeployedProcessResult(p.getBpmnProcessId(), p.getVersion(), p.getProcessDefinitionKey()))
                    .collect(Collectors.toList());

            return new DeployResult(event.getKey(), processes);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public long createProcessInstance(long processDefinitionKey, Map<String, Object> variables) {
        try {
            // Step 1: dispatch CreateProcessInstanceCommand with JSON-plain variables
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
            // Step 1: dispatch CancelProcessInstanceCommand
            zeebeClient.newCancelInstanceCommand(processInstanceKey).send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public List<ActivatedJobResult> activateJobs(String jobType, int maxJobsToActivate, String workerName, Duration timeout) {
        try {
            // Step 1: dispatch ActivateJobsCommand for a single job type (no multi-type fetch in Zeebe)
            ActivateJobsResponse response = zeebeClient.newActivateJobsCommand()
                    .jobType(jobType)
                    .maxJobsToActivate(maxJobsToActivate)
                    .workerName(workerName)
                    .timeout(timeout)
                    .send()
                    .get(timeout.toSeconds() + COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);

            // Step 2: map each activated job into the platform DTO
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
            // Step 1: dispatch CompleteJobCommand with JSON-plain output variables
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
            // Step 1: dispatch FailJobCommand with native retryBackOff (Zeebe >= 8.1)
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
            // Step 1: dispatch ThrowErrorCommand with a business error code and variables for the error branch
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
            // Step 1: dispatch UpdateJobTimeoutCommand (Zeebe 8.x native, replaces Camunda 7's extendLock)
            zeebeClient.newUpdateJobTimeoutCommand(jobKey)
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
            // Step 1: dispatch UpdateRetriesCommand — Zeebe auto-resolves the incident when retries > 0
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
            // Step 1: dispatch ResolveIncidentCommand for non-job-linked incidents
            zeebeClient.newResolveIncidentCommand(incidentKey).send()
                    .get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void modifyProcessInstance(long processInstanceKey, String targetElementId, Long terminateElementInstanceKey) {
        try {
            // Step 1: build the ModifyProcessInstanceCommand activating the target element
            var step = zeebeClient.newModifyProcessInstanceCommand(processInstanceKey)
                    .activateElement(targetElementId);

            // Step 2: optionally terminate the source element instance in the same command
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
    public void migrateProcessInstance(long processInstanceKey, long targetProcessDefinitionKey, Map<String, String> mappingInstructions) {
        try {
            // Step 1: build the migration plan with one mapping instruction per BPMN element
            var planStep = zeebeClient.newMigrateProcessInstanceCommand(processInstanceKey)
                    .migrationPlan()
                    .withTargetProcessDefinitionKey(targetProcessDefinitionKey);

            var mappingStep = planStep;
            for (Map.Entry<String, String> mapping : mappingInstructions.entrySet()) {
                mappingStep = mappingStep.addMappingInstruction(mapping.getKey(), mapping.getValue());
            }

            // Step 2: dispatch the migration command (one gRPC call per instance — no batch support in Zeebe)
            mappingStep.done().send().get(COMMAND_TIMEOUT.toSeconds(), TimeUnit.SECONDS);
        } catch (Exception ex) {
            throw translate(ex);
        }
    }

    @Override
    public void setVariables(long scopeKey, Map<String, Object> variables, boolean local) {
        try {
            // Step 1: dispatch SetVariablesCommand — local=true targets a sub-scope, false targets the root instance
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
        // Step 1: measure latency around a TopologyCommand call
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

    /**
     * Translates low-level gRPC/future exceptions into platform BusinessExceptions.
     * Delegated here (rather than in GlobalExceptionHandler) so each call site
     * gets a context-appropriate error code where possible.
     */
    private BusinessException translate(Exception ex) {
        Throwable cause = ex instanceof ExecutionException ? ex.getCause() : ex;

        if (cause instanceof TimeoutException) {
            return BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, "Zeebe command timed out");
        }
        if (cause instanceof StatusRuntimeException grpcEx) {
            return switch (grpcEx.getStatus().getCode()) {
                case NOT_FOUND -> BusinessException.of(ErrorCode.JOB_NOT_FOUND, grpcEx.getStatus().getDescription());
                case FAILED_PRECONDITION -> BusinessException.of(ErrorCode.JOB_DEADLINE_EXCEEDED, grpcEx.getStatus().getDescription());
                case PERMISSION_DENIED -> BusinessException.of(ErrorCode.JOB_LOCKED_BY_OTHER, grpcEx.getStatus().getDescription());
                case UNAVAILABLE, DEADLINE_EXCEEDED -> BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, "Zeebe Gateway unavailable");
                default -> BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, grpcEx.getStatus().getDescription());
            };
        }
        return BusinessException.of(ErrorCode.ENGINE_UNAVAILABLE, "Unexpected Zeebe engine error: " + cause.getMessage());
    }
}
