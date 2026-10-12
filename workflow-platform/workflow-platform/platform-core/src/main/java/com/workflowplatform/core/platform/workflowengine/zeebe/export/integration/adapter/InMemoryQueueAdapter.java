package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.adapter;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import com.workflowplatform.core.platform.workflowengine.zeebe.export.integration.QueuePort;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class InMemoryQueueAdapter implements QueuePort {

  private static final Logger log = LoggerFactory.getLogger(InMemoryQueueAdapter.class);
  private static final int DEFAULT_CAPACITY = 10_000;
  private static final int WARN_THRESHOLD = 500;
  private static final long WARN_LOG_INTERVAL_MS = 30_000L;

  private final BlockingQueue<ZeebeExportedRecord> queue;
  private final int capacity;
  private final AtomicLong enqueuedTotal = new AtomicLong();
  private final AtomicLong dequeuedTotal = new AtomicLong();
  private final AtomicLong droppedTotal = new AtomicLong();
  private volatile long lastWarnAt = 0L;

  public InMemoryQueueAdapter() {
    this(DEFAULT_CAPACITY);
  }

  public InMemoryQueueAdapter(int capacity) {
    if (capacity < 1) {
      throw new IllegalArgumentException("capacity must be positive");
    }
    this.capacity = capacity;
    this.queue = new LinkedBlockingQueue<>(capacity);
  }

  @Override
  public void enqueue(List<ZeebeExportedRecord> records) {
    if (records == null || records.isEmpty()) {
      return;
    }
    int accepted = 0;
    int dropped = 0;
    for (ZeebeExportedRecord record : records) {
      if (queue.offer(record)) {
        accepted++;
      } else {
        dropped++;
      }
    }
    enqueuedTotal.addAndGet(accepted);
    if (dropped > 0) {
      droppedTotal.addAndGet(dropped);
      log.warn(
          "queue_full accepted={} dropped={} queueSize={} capacity={} totalDropped={}",
          accepted,
          dropped,
          queue.size(),
          capacity,
          droppedTotal.get());
    }
    warnIfHighWatermark();
  }

  @Override
  public ZeebeExportedRecord dequeue() {
    ZeebeExportedRecord record = queue.poll();
    if (record != null) {
      dequeuedTotal.incrementAndGet();
    }
    return record;
  }

  @Override
  public int size() {
    return queue.size();
  }

  private void warnIfHighWatermark() {
    int currentSize = queue.size();
    long now = System.currentTimeMillis();
    if (currentSize >= WARN_THRESHOLD && (now - lastWarnAt) >= WARN_LOG_INTERVAL_MS) {
      lastWarnAt = now;
      log.warn(
          "queue_high_watermark queueSize={} threshold={} enqueuedTotal={} dequeuedTotal={}"
              + " droppedTotal={}",
          currentSize,
          WARN_THRESHOLD,
          enqueuedTotal.get(),
          dequeuedTotal.get(),
          droppedTotal.get());
    }
  }
}
