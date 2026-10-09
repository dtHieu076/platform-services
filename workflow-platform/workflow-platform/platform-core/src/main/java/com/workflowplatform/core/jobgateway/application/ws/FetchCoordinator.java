package com.workflowplatform.core.jobgateway.application.ws;

import com.workflowplatform.core.jobgateway.application.port.out.JobCommandPort;
import com.workflowplatform.core.jobgateway.application.ws.message.WsMessages;
import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobKey;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.LongPollTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.RetryBackoff;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import jakarta.annotation.PreDestroy;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class FetchCoordinator {

  private final JobCommandPort jobs;
  private final WorkerSessionRegistry registry;
  private final ExecutorService fetchExecutor;

  public FetchCoordinator(
      JobCommandPort jobs,
      WorkerSessionRegistry registry,
      @Value("${platform.worker-ws.fetch-executor-size:16}") int poolSize) {
    this.jobs = jobs;
    this.registry = registry;
    this.fetchExecutor = Executors.newFixedThreadPool(poolSize, namedFactory("ws-fetch"));
    log.info("fetch_coordinator_initialized poolSize={}", poolSize);
  }

  public void onCapacity(String sessionId, int slots) {
    registry
        .find(sessionId)
        .ifPresent(
            session -> {
              session.onCapacityReported(slots);
              tryFetchFor(session);
            });
  }

  public void onJobFinished(String sessionId, long jobKey) {
    registry.find(sessionId).ifPresent(s -> s.onJobFinished(jobKey));
  }

  public void onHeartbeat(String sessionId, List<Long> activeJobKeys) {
    registry.find(sessionId).ifPresent(WorkerSession::onHeartbeat);
  }

  public void onSessionClosed(WorkerSession session) {
    for (Long jobKey : session.activeJobKeys()) {
      try {
        jobs.fail(
            JobKey.of(jobKey),
            "Worker disconnected",
            "Session closed unexpectedly",
            RetryBackoff.of(null));
      } catch (RuntimeException e) {
        log.warn("release_inflight_failed jobKey={} error={}", jobKey, e.getMessage());
      }
    }
  }

  private void tryFetchFor(WorkerSession session) {
    int requestable = session.requestableSlots();
    if (requestable <= 0 || session.isClosed()) return;

    List<String> topics = List.copyOf(session.getGrantedTopics());
    if (topics.isEmpty()) return;

    int perTopic = Math.max(1, requestable / topics.size());
    for (String topic : topics) {
      int budget = Math.min(perTopic, requestable);
      if (budget <= 0) break;
      fetchExecutor.submit(() -> fetchOne(session, topic, budget));
    }
  }

  private void fetchOne(WorkerSession session, String topic, int budget) {
    try {
      List<ActivatedJob> activated =
          jobs.fetch(
              List.of(TopicName.of(topic)),
              MaxJobs.of(budget),
              JobTimeout.of(session.getJobTimeoutMs()),
              LongPollTimeout.of(0L)); // KHÔNG long-poll ở Zeebe

      if (activated.isEmpty()) return;

      for (ActivatedJob job : activated) {
        if (session.isClosed()) return;
        session.onJobDispatched(job.jobKey().value());
        session.send(
            WsMessages.Job.of(
                job.jobKey().value(),
                job.topicName().value(),
                job.processInstanceId() == null ? null : job.processInstanceId().toString(),
                job.processKey(),
                job.elementId(),
                job.elementName(),
                null, // elementInstanceKey chưa có trong domain
                job.variables(),
                job.deadline(),
                job.retryCount()));
      }
    } catch (RuntimeException e) {
      log.error(
          "fetch_failed sessionId={} workerId={} topic={} budget={}",
          session.getSessionId(),
          session.getWorkerId(),
          topic,
          budget,
          e);
      // Không retry ngay — chờ worker báo capacity tiếp theo
    }
  }

  @PreDestroy
  void shutdown() {
    fetchExecutor.shutdownNow();
    log.info("fetch_coordinator_shutdown");
  }

  private static ThreadFactory namedFactory(String prefix) {
    AtomicInteger counter = new AtomicInteger(1);
    return r -> {
      Thread t = new Thread(r, prefix + "-" + counter.getAndIncrement());
      t.setDaemon(true);
      return t;
    };
  }
}
