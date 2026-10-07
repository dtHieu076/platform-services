package com.workflowplatform.core.jobgateway.application.usecase;

import com.workflowplatform.core.jobgateway.application.command.HeartbeatCommand;
import com.workflowplatform.core.jobgateway.application.mapper.HeartbeatViewMapper;
import com.workflowplatform.core.jobgateway.application.port.in.HeartbeatUseCase;
import com.workflowplatform.core.jobgateway.application.port.out.ActiveJobRegistryPort;
import com.workflowplatform.core.jobgateway.application.port.out.RateLimitPort;
import com.workflowplatform.core.jobgateway.application.port.out.ServiceCredentialAuthenticationPort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerLifecyclePort;
import com.workflowplatform.core.jobgateway.application.port.out.WorkerTimePort;
import com.workflowplatform.core.jobgateway.application.view.HeartbeatView;
import com.workflowplatform.core.jobgateway.domain.valueobject.ApiKey;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HeartbeatHandler implements HeartbeatUseCase {

  private static final Logger LOG = LoggerFactory.getLogger(HeartbeatHandler.class);

  private final ServiceCredentialAuthenticationPort authentication;
  private final WorkerLifecyclePort workers;
  private final ActiveJobRegistryPort activeJobs;
  private final RateLimitPort rateLimit;
  private final WorkerTimePort time;
  private final HeartbeatViewMapper mapper;

  public HeartbeatHandler(
      ServiceCredentialAuthenticationPort authentication,
      WorkerLifecyclePort workers,
      ActiveJobRegistryPort activeJobs,
      RateLimitPort rateLimit,
      WorkerTimePort time,
      HeartbeatViewMapper mapper) {

    this.authentication = Objects.requireNonNull(authentication, "authentication");
    this.workers = Objects.requireNonNull(workers, "workers");
    this.activeJobs = Objects.requireNonNull(activeJobs, "activeJobs");
    this.rateLimit = Objects.requireNonNull(rateLimit, "rateLimit");
    this.time = Objects.requireNonNull(time, "time");
    this.mapper = Objects.requireNonNull(mapper, "mapper");
  }

  @Override
  public HeartbeatView execute(HeartbeatCommand command) {
    Objects.requireNonNull(command, "command");

    long startedAtNanos = System.nanoTime();
    List<Long> activeJobKeys = sortedJobKeys(command.activeJobKeys());

    LOG.info(
        "core_heartbeat_started workerId={} environment={}"
            + " activeJobCount={} activeJobKeys={}"
            + " deadlineExtensionAdapter={}",
        command.workerId(),
        command.environment(),
        activeJobKeys.size(),
        activeJobKeys,
        activeJobs.getClass().getName());

    try {
      var principal =
          authentication.authenticate(ApiKey.of(command.apiKey()), command.environment());

      LOG.debug(
          "core_heartbeat_authenticated workerId={}" + " environment={} activeJobCount={}",
          command.workerId(),
          command.environment(),
          activeJobKeys.size());

      rateLimit.check(principal, "worker.heartbeat");

      Instant heartbeatAt = time.now();

      var result =
          workers.heartbeat(
              command.workerId(),
              principal.serviceId().value(),
              principal.environmentId(),
              command.metadata(),
              heartbeatAt);

      LOG.info(
          "core_worker_heartbeat_processed workerId={}"
              + " acknowledged={} requiresReregister={}"
              + " heartbeatAt={} activeJobCount={}",
          command.workerId(),
          result.acknowledged(),
          result.requiresReregister(),
          heartbeatAt,
          activeJobKeys.size());

      if (!result.acknowledged()) {
        Instant responseAt = time.now();

        LOG.warn(
            "core_heartbeat_not_acknowledged workerId={}"
                + " environment={} activeJobCount={}"
                + " activeJobKeys={} requiresReregister={}"
                + " deadlineExtensionAttempted=false"
                + " elapsedMs={}",
            command.workerId(),
            command.environment(),
            activeJobKeys.size(),
            activeJobKeys,
            result.requiresReregister(),
            elapsedMillis(startedAtNanos));

        return mapper.toView(false, 0, responseAt, result.requiresReregister());
      }

      long extensionStartedAtNanos = System.nanoTime();

      LOG.info(
          "core_deadline_extension_started workerId={}"
              + " requestedJobCount={} requestedJobKeys={}"
              + " adapter={}",
          command.workerId(),
          activeJobKeys.size(),
          activeJobKeys,
          activeJobs.getClass().getName());

      int reportedExtendedCount = activeJobs.extendDeadlines(command.workerId(), activeJobKeys);

      long extensionElapsedMs = elapsedMillis(extensionStartedAtNanos);

      /*
       * Tên trường cố ý dùng "adapterReportedExtendedCount".
       *
       * Giá trị trả về của port chỉ là kết quả do adapter báo cáo.
       * HeartbeatHandler không có đủ thông tin để khẳng định Zeebe
       * đã thực sự ACK việc gia hạn deadline.
       */
      LOG.info(
          "core_deadline_extension_finished workerId={}"
              + " requestedJobCount={} requestedJobKeys={}"
              + " adapterReportedExtendedCount={}"
              + " adapter={} elapsedMs={}",
          command.workerId(),
          activeJobKeys.size(),
          activeJobKeys,
          reportedExtendedCount,
          activeJobs.getClass().getName(),
          extensionElapsedMs);

      if (reportedExtendedCount != activeJobKeys.size()) {
        LOG.warn(
            "core_deadline_extension_count_mismatch workerId={}"
                + " requestedJobCount={}"
                + " adapterReportedExtendedCount={}"
                + " requestedJobKeys={} adapter={}",
            command.workerId(),
            activeJobKeys.size(),
            reportedExtendedCount,
            activeJobKeys,
            activeJobs.getClass().getName());
      }

      Instant responseAt = time.now();

      LOG.info(
          "core_heartbeat_succeeded workerId={} environment={}"
              + " activeJobCount={} activeJobKeys={}"
              + " adapterReportedExtendedCount={}"
              + " deadlineExtensionAdapter={}"
              + " responseAt={} elapsedMs={}",
          command.workerId(),
          command.environment(),
          activeJobKeys.size(),
          activeJobKeys,
          reportedExtendedCount,
          activeJobs.getClass().getName(),
          responseAt,
          elapsedMillis(startedAtNanos));

      return mapper.toView(true, reportedExtendedCount, responseAt, false);
    } catch (RuntimeException exception) {
      LOG.error(
          "core_heartbeat_failed workerId={} environment={}"
              + " activeJobCount={} activeJobKeys={}"
              + " deadlineExtensionAdapter={}"
              + " elapsedMs={} errorType={} errorMessage={}",
          command.workerId(),
          command.environment(),
          activeJobKeys.size(),
          activeJobKeys,
          activeJobs.getClass().getName(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  private static List<Long> sortedJobKeys(List<Long> jobKeys) {
    if (jobKeys == null || jobKeys.isEmpty()) {
      return List.of();
    }

    List<Long> sorted = new ArrayList<>(jobKeys);
    sorted.removeIf(Objects::isNull);
    Collections.sort(sorted);

    return List.copyOf(sorted);
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }
}
