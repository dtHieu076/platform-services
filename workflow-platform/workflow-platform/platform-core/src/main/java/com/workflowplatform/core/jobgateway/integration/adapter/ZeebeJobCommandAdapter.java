package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.jobgateway.domain.model.JobGatewayCommandResult;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.integration.JobCommandPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.config.ZeebeClientConfiguration.ZeebeClientHolder;
import com.workflowplatform.core.platform.workflowengine.zeebe.error.ZeebeExceptionTranslator;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Unary command adapter tới Zeebe.
 *
 * <p>Việc fetch job (trước đây dùng ActivateJobs long-poll) đã được tách sang {@link
 * ZeebeJobStreamAdapter}. Adapter này chỉ còn phát lệnh complete / fail / throwBpmnError.
 */
@Component
public final class ZeebeJobCommandAdapter implements JobCommandPort {

  private static final Logger LOG = LoggerFactory.getLogger(ZeebeJobCommandAdapter.class);

  private final ZeebeClientHolder zeebeClientHolder;
  private final ZeebeExceptionTranslator exceptions;
  private final Clock clock;

  public ZeebeJobCommandAdapter(
      ZeebeClientHolder zeebeClientHolder, ZeebeExceptionTranslator exceptions, Clock clock) {
    this.zeebeClientHolder = zeebeClientHolder;
    this.exceptions = exceptions;
    this.clock = clock;
  }

  // =================================================================
  // Complete
  // =================================================================

  @Override
  public JobGatewayCommandResult complete(JobKey jobKey, Map<String, Object> variables) {
    Objects.requireNonNull(jobKey, "jobKey");

    Map<String, Object> safeVariables = variables == null ? Map.of() : variables;

    long startedAtNanos = System.nanoTime();
    LOG.info(
        "zeebe_complete_command_started jobKey={} variableCount={} variableNames={}",
        jobKey.value(),
        safeVariables.size(),
        variableNames(safeVariables));

    try {
      return exceptions.execute(
          "complete job",
          () -> {
            zeebeClientHolder
                .current()
                .newCompleteCommand(jobKey.value())
                .variables(safeVariables)
                .send()
                .join();

            Instant completedAt = clock.instant();
            LOG.info(
                "zeebe_complete_command_acknowledged jobKey={} completedAt={} elapsedMs={}",
                jobKey.value(),
                completedAt,
                elapsedMillis(startedAtNanos));

            return new JobGatewayCommandResult(
                jobKey, "completed", null, false, null, null, completedAt);
          });
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_complete_command_failed jobKey={} elapsedMs={} errorType={} errorMessage={}",
          jobKey.value(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);
      throw exception;
    }
  }

  // =================================================================
  // Fail
  // =================================================================

  @Override
  public JobGatewayCommandResult fail(
      JobKey jobKey, String errorMessage, String errorDetails, RetryBackoff retryBackoff) {

    Objects.requireNonNull(jobKey, "jobKey");

    long startedAtNanos = System.nanoTime();
    LOG.info("zeebe_fail_command_started jobKey={}", jobKey.value());

    try {
      return exceptions.execute(
          "fail job",
          () -> {
            String combined = combineErrorMessage(errorMessage, errorDetails);

            zeebeClientHolder
                .current()
                .newFailCommand(jobKey.value())
                .retries(0)
                .errorMessage(combined)
                .send()
                .join();

            Instant failedAt = clock.instant();
            LOG.info(
                "zeebe_fail_command_acknowledged jobKey={} failedAt={} elapsedMs={}",
                jobKey.value(),
                failedAt,
                elapsedMillis(startedAtNanos));

            return new JobGatewayCommandResult(jobKey, "failed", 0, false, null, null, failedAt);
          });
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_fail_command_failed jobKey={} elapsedMs={} errorType={} errorMessage={}",
          jobKey.value(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);
      throw exception;
    }
  }

  // =================================================================
  // Throw BPMN error
  // =================================================================

  @Override
  public JobGatewayCommandResult throwBpmnError(
      JobKey jobKey, String errorCode, String errorMessage, Map<String, Object> variables) {

    Objects.requireNonNull(jobKey, "jobKey");

    Map<String, Object> safeVariables = variables == null ? Map.of() : variables;

    long startedAtNanos = System.nanoTime();
    LOG.info("zeebe_bpmn_error_command_started jobKey={} errorCode={}", jobKey.value(), errorCode);

    try {
      return exceptions.execute(
          "throw bpmn error",
          () -> {
            zeebeClientHolder
                .current()
                .newThrowErrorCommand(jobKey.value())
                .errorCode(errorCode)
                .errorMessage(errorMessage == null ? "" : errorMessage)
                .variables(safeVariables)
                .send()
                .join();

            Instant completedAt = clock.instant();
            LOG.info(
                "zeebe_bpmn_error_command_acknowledged jobKey={} errorCode={} elapsedMs={}",
                jobKey.value(),
                errorCode,
                elapsedMillis(startedAtNanos));

            return new JobGatewayCommandResult(
                jobKey, "bpmn_error_thrown", null, false, null, errorCode, completedAt);
          });
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_bpmn_error_command_failed jobKey={} errorCode={} elapsedMs={} errorMessage={}",
          jobKey.value(),
          errorCode,
          elapsedMillis(startedAtNanos),
          exception.getMessage(),
          exception);
      throw exception;
    }
  }

  // =================================================================
  // Helpers
  // =================================================================

  private static String combineErrorMessage(String message, String details) {
    if (details == null || details.isBlank()) {
      return message;
    }
    return message + "\n---\n" + details;
  }

  private static Set<String> variableNames(Map<String, Object> variables) {
    if (variables == null || variables.isEmpty()) {
      return Set.of();
    }
    return new TreeSet<>(variables.keySet());
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
