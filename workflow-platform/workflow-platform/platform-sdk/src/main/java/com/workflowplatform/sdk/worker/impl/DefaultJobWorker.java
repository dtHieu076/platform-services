package com.workflowplatform.sdk.worker.impl;

import com.workflowplatform.sdk.api.transport.JobStream;
import com.workflowplatform.sdk.worker.JobWorker;
import com.workflowplatform.sdk.worker.config.WorkerConfig;
import com.workflowplatform.sdk.worker.lifecycle.GracefulShutdown;
import com.workflowplatform.sdk.worker.lifecycle.HeartbeatLoop;
import com.workflowplatform.sdk.worker.lifecycle.JobDispatcher;
import com.workflowplatform.sdk.worker.lifecycle.ThreadPoolManager;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Default {@link JobWorker} implementation returned by {@code JobWorkerBuilder.open()}.
 * Package-private — callers only ever see the {@code JobWorker} interface.
 *
 * <p><b>Vòng 8 Lượt 2:</b> owns a {@link JobStream} (previously a concrete {@code FetchLoop}) so
 * future Kafka mode can plug in without touching this class.
 */
public final class DefaultJobWorker implements JobWorker {

  private static final Logger LOG = LoggerFactory.getLogger(DefaultJobWorker.class);

  private final WorkerConfig config;
  private final JobStream jobStream;
  private final JobDispatcher dispatcher;
  private final HeartbeatLoop heartbeatLoop;
  private final ThreadPoolManager pool;
  private final GracefulShutdown shutdown;

  private final AtomicBoolean started = new AtomicBoolean(false);
  private final AtomicBoolean closed = new AtomicBoolean(false);

  public DefaultJobWorker(
      WorkerConfig config,
      JobStream jobStream,
      JobDispatcher dispatcher,
      HeartbeatLoop heartbeatLoop,
      ThreadPoolManager pool,
      GracefulShutdown shutdown) {
    this.config = config;
    this.jobStream = jobStream;
    this.dispatcher = dispatcher;
    this.heartbeatLoop = heartbeatLoop;
    this.pool = pool;
    this.shutdown = shutdown;
  }

  public void start() {
    if (!started.compareAndSet(false, true)) return;
    LOG.info("worker={} — starting (topics={})", config.getWorkerId(), config.getTopics());
    heartbeatLoop.start();
    jobStream.start(dispatcher::dispatch);
  }

  @Override
  public boolean isRunning() {
    return started.get() && !closed.get() && jobStream.isRunning();
  }

  @Override
  public void close() {
    if (!closed.compareAndSet(false, true)) {
      return;
    }
    shutdown.execute();
  }
}
