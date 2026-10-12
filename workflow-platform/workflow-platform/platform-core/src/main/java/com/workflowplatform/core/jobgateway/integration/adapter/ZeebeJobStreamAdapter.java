package com.workflowplatform.core.jobgateway.integration.adapter;

import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import com.workflowplatform.core.jobgateway.integration.JobStreamPort;
import com.workflowplatform.core.jobgateway.integration.ProcessInstanceLookupPort;
import com.workflowplatform.core.platform.workflowengine.zeebe.config.ZeebeClientConfiguration.ZeebeClientHolder;
import io.camunda.zeebe.client.ZeebeClient;
import io.camunda.zeebe.client.api.ZeebeFuture;
import io.camunda.zeebe.client.api.response.StreamJobsResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public final class ZeebeJobStreamAdapter implements JobStreamPort {

  private static final Logger LOG = LoggerFactory.getLogger(ZeebeJobStreamAdapter.class);

  private final ZeebeClientHolder zeebeClientHolder;
  private final ProcessInstanceLookupPort processInstances;

  public ZeebeJobStreamAdapter(
      ZeebeClientHolder zeebeClientHolder, ProcessInstanceLookupPort processInstances) {

    this.zeebeClientHolder = Objects.requireNonNull(zeebeClientHolder, "zeebeClientHolder");

    this.processInstances = Objects.requireNonNull(processInstances, "processInstances");
  }

  @Override
  public StreamSubscription openStream(StreamRequest request, StreamListener listener) {

    Objects.requireNonNull(request, "request");
    Objects.requireNonNull(listener, "listener");

    String topic = request.topic().value();
    Duration lockTimeout = Duration.ofMillis(request.lockTimeout().millis());
    Duration openTimeout = request.openTimeout();
    long startedAtNanos = System.nanoTime();

    ZeebeClient client = zeebeClientHolder.current();

    LOG.info(
        "zeebe_stream_open_requested" + " topic={} lockTimeoutMs={} bufferSize={}",
        topic,
        lockTimeout.toMillis(),
        request.bufferSize().value());

    try {
      /*
       * StreamJobsCommand không hỗ trợ maxJobsToActivate.
       * Backpressure được quản lý tại StreamLifecycleManager và WorkerSession.
       */
      ZeebeFuture<StreamJobsResponse> future =
          client
              .newStreamJobsCommand()
              .jobType(topic)
              .consumer(
                  zeebeJob -> {
                    if (zeebeJob == null) {
                      LOG.error(
                          "zeebe_stream_job_rejected" + " topic={} reason=null_activated_job",
                          topic);
                      return;
                    }

                    long jobReceivedAtNanos = System.nanoTime();

                    LOG.info(
                        "zeebe_stream_job_received"
                            + " topic={} jobKey={} processInstanceKey={}"
                            + " elementId={} retries={} deadlineEpochMs={}",
                        topic,
                        zeebeJob.getKey(),
                        zeebeJob.getProcessInstanceKey(),
                        zeebeJob.getElementId(),
                        zeebeJob.getRetries(),
                        zeebeJob.getDeadline());

                    try {
                      ActivatedJob mapped = mapToDomain(zeebeJob);

                      LOG.debug(
                          "zeebe_stream_job_mapped"
                              + " topic={} jobKey={} processInstanceId={}"
                              + " elapsedMs={}",
                          topic,
                          zeebeJob.getKey(),
                          mapped.processInstanceId(),
                          elapsedMillis(jobReceivedAtNanos));

                      listener.onJob(mapped);

                      LOG.info(
                          "zeebe_stream_job_delivered"
                              + " topic={} jobKey={} processInstanceId={}"
                              + " elapsedMs={}",
                          topic,
                          zeebeJob.getKey(),
                          mapped.processInstanceId(),
                          elapsedMillis(jobReceivedAtNanos));
                    } catch (RuntimeException exception) {
                      LOG.error(
                          "zeebe_stream_consumer_failed"
                              + " topic={} jobKey={} processInstanceKey={}"
                              + " elapsedMs={} errorType={} errorMessage={}",
                          topic,
                          zeebeJob.getKey(),
                          zeebeJob.getProcessInstanceKey(),
                          elapsedMillis(jobReceivedAtNanos),
                          exception.getClass().getName(),
                          exception.getMessage(),
                          exception);
                    }
                  })
              .timeout(lockTimeout)
              .send();

      ZeebeStreamSubscription subscription =
          new ZeebeStreamSubscription(request.topic(), future, listener);

      LOG.info(
          "zeebe_stream_open_submitted"
              + " topic={} lockTimeoutMs={}"
              + " bufferSize={} elapsedMs={}",
          topic,
          lockTimeout.toMillis(),
          request.bufferSize().value(),
          elapsedMillis(startedAtNanos));

      return subscription;
    } catch (RuntimeException exception) {
      LOG.error(
          "zeebe_stream_open_failed"
              + " topic={} lockTimeoutMs={} openTimeoutMs={}"
              + " bufferSize={} elapsedMs={}"
              + " errorType={} errorMessage={}",
          topic,
          lockTimeout.toMillis(),
          openTimeout.toMillis(),
          request.bufferSize().value(),
          elapsedMillis(startedAtNanos),
          exception.getClass().getName(),
          exception.getMessage(),
          exception);

      throw exception;
    }
  }

  // =================================================================
  // Mapping
  // =================================================================

  private ActivatedJob mapToDomain(io.camunda.zeebe.client.api.response.ActivatedJob zeebeJob) {

    Objects.requireNonNull(zeebeJob, "zeebeJob");

    UUID processInstanceId = null;

    try {
      processInstanceId =
          processInstances
              .findInstanceIdByZeebeProcessInstanceKey(zeebeJob.getProcessInstanceKey())
              .orElse(null);
    } catch (RuntimeException exception) {
      /*
       * Không làm mất job chỉ vì read model của process instance chưa đồng bộ.
       * Job vẫn được chuyển tiếp với processInstanceId bằng null.
       */
      LOG.warn(
          "zeebe_process_instance_lookup_failed"
              + " processInstanceKey={} jobKey={}"
              + " errorType={} errorMessage={}",
          zeebeJob.getProcessInstanceKey(),
          zeebeJob.getKey(),
          exception.getClass().getName(),
          exception.getMessage());
    }

    Instant deadline = Instant.ofEpochMilli(zeebeJob.getDeadline());

    return new ActivatedJob(
        JobKey.of(zeebeJob.getKey()),
        TopicName.of(zeebeJob.getType()),
        processInstanceId,
        zeebeJob.getBpmnProcessId(),
        zeebeJob.getElementId(),
        null,
        zeebeJob.getVariablesAsMap(),
        deadline,
        zeebeJob.getRetries());
  }

  private static long elapsedMillis(long startedAtNanos) {
    return (System.nanoTime() - startedAtNanos) / 1_000_000L;
  }

  // =================================================================
  // Subscription
  // =================================================================

  private static final class ZeebeStreamSubscription implements StreamSubscription {

    private final TopicName topic;
    private final ZeebeFuture<StreamJobsResponse> future;
    private final StreamListener listener;

    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final AtomicBoolean closeNotified = new AtomicBoolean(false);

    private ZeebeStreamSubscription(
        TopicName topic, ZeebeFuture<StreamJobsResponse> future, StreamListener listener) {

      this.topic = Objects.requireNonNull(topic, "topic");
      this.future = Objects.requireNonNull(future, "future");
      this.listener = Objects.requireNonNull(listener, "listener");

      observeCompletion();
    }

    private void observeCompletion() {
      future.whenComplete(
          (response, throwable) -> {
            closed.set(true);

            if (throwable == null) {
              LOG.warn(
                  "zeebe_stream_completed" + " topic={} reason=broker_stream_completed",
                  topic.value());

              notifyStreamClosed(null);
              return;
            }

            Throwable cause = unwrapCompletionCause(throwable);

            /*
             * Cancellation thường xuất hiện khi close() chủ động hủy future.
             * Đây không phải transport failure.
             */
            if (cause instanceof CancellationException) {
              LOG.info(
                  "zeebe_stream_cancelled" + " topic={} reason=subscription_closed", topic.value());

              notifyStreamClosed(null);
              return;
            }

            LOG.error(
                "zeebe_stream_failed" + " topic={} errorType={} errorMessage={}",
                topic.value(),
                cause.getClass().getName(),
                cause.getMessage(),
                cause);

            notifyStreamClosed(cause);
          });
    }

    @Override
    public TopicName topic() {
      return topic;
    }

    @Override
    public boolean isActive() {
      return !closed.get() && !future.isDone();
    }

    @Override
    public void close() {
      if (!closed.compareAndSet(false, true)) {
        return;
      }

      try {
        boolean cancelled = future.cancel(true);

        LOG.info(
            "zeebe_stream_close_requested" + " topic={} futureCancelled={}",
            topic.value(),
            cancelled);
      } catch (RuntimeException exception) {
        LOG.warn(
            "zeebe_stream_close_failed" + " topic={} errorType={} errorMessage={}",
            topic.value(),
            exception.getClass().getName(),
            exception.getMessage(),
            exception);

        notifyStreamClosed(exception);
        return;
      }

      /*
       * Không phụ thuộc hoàn toàn vào completion callback của future.
       * closeNotified bảo đảm listener chỉ nhận một thông báo đóng stream.
       */
      notifyStreamClosed(null);
    }

    private void notifyStreamClosed(Throwable cause) {
      if (!closeNotified.compareAndSet(false, true)) {
        return;
      }

      try {
        listener.onStreamClosed(cause);
      } catch (RuntimeException listenerException) {
        LOG.error(
            "zeebe_stream_close_listener_failed"
                + " topic={} originalCauseType={}"
                + " listenerErrorType={} listenerErrorMessage={}",
            topic.value(),
            cause == null ? null : cause.getClass().getName(),
            listenerException.getClass().getName(),
            listenerException.getMessage(),
            listenerException);
      }
    }

    private static Throwable unwrapCompletionCause(Throwable throwable) {
      Throwable current = Objects.requireNonNull(throwable, "throwable");

      while ((current instanceof CompletionException || current instanceof ExecutionException)
          && current.getCause() != null) {
        current = current.getCause();
      }

      return current;
    }
  }
}
