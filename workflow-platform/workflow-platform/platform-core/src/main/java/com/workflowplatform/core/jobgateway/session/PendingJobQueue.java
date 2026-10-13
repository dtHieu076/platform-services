package com.workflowplatform.core.jobgateway.session;

import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Bounded per-topic queue giữ job khi chưa dispatch được xuống worker session.
 *
 * <p>Đây là lớp đệm giữa Zeebe stream (push) và worker session. Job được đẩy vào đây khi {@link
 * StreamLifecycleManager.TopicStream#onJob} không tìm thấy session có slot. Job trong queue được
 * {@link LockExtender} renew lock định kỳ để tránh bị Zeebe redeliver sau lock timeout.
 *
 * <p><b>Nguyên tắc:</b>
 *
 * <ul>
 *   <li>Bounded: mỗi topic có capacity riêng, khi đầy caller phải fail explicit.
 *   <li>Thread-safe: dùng {@link ConcurrentLinkedQueue} + counter CAS để offer/poll O(1).
 *   <li>Zero silent drop: không bao giờ bỏ rơi job mà không thông báo cho caller.
 * </ul>
 */
@Component
public class PendingJobQueue {

  private static final Logger LOG = LoggerFactory.getLogger(PendingJobQueue.class);

  private final ConcurrentHashMap<String, ConcurrentLinkedQueue<QueuedJob>> queues =
      new ConcurrentHashMap<>();
  private final ConcurrentHashMap<String, AtomicInteger> sizes = new ConcurrentHashMap<>();

  private final int capacityPerTopic;

  public PendingJobQueue(
      @Value("${platform.zeebe.stream.pending-queue.capacity:10000}") int capacityPerTopic) {
    this.capacityPerTopic = Math.max(1, capacityPerTopic);
    LOG.info("pending_job_queue_initialized capacityPerTopic={}", this.capacityPerTopic);
  }

  /**
   * Đẩy job vào queue của topic.
   *
   * @return true nếu accept, false nếu queue đầy → caller phải fail explicit về Zeebe.
   */
  public boolean offer(String topic, ActivatedJob job, Instant lockDeadline) {
    Objects.requireNonNull(topic, "topic");
    Objects.requireNonNull(job, "job");

    AtomicInteger size = sizes.computeIfAbsent(topic, k -> new AtomicInteger(0));

    // Bounded reserve qua CAS để tránh vượt capacity
    while (true) {
      int current = size.get();
      if (current >= capacityPerTopic) {
        return false;
      }
      if (size.compareAndSet(current, current + 1)) {
        break;
      }
    }

    queueFor(topic).offer(new QueuedJob(job, Instant.now(), lockDeadline));
    return true;
  }

  /** Lấy job ra khỏi queue, trả null nếu rỗng. */
  public QueuedJob poll(String topic) {
    ConcurrentLinkedQueue<QueuedJob> q = queues.get(topic);
    if (q == null) {
      return null;
    }
    QueuedJob job = q.poll();
    if (job != null) {
      AtomicInteger size = sizes.get(topic);
      if (size != null) {
        size.decrementAndGet();
      }
    }
    return job;
  }

  /** Số job đang chờ của topic. */
  public int size(String topic) {
    AtomicInteger size = sizes.get(topic);
    return size == null ? 0 : size.get();
  }

  /** Tổng số job đang chờ tất cả topic. */
  public int totalSize() {
    return sizes.values().stream().mapToInt(AtomicInteger::get).sum();
  }

  /**
   * Snapshot read-only toàn bộ queue — dùng cho {@link LockExtender} và metrics. Iterator của
   * {@link ConcurrentLinkedQueue} là weakly consistent nên không cần lock.
   */
  public Map<String, List<QueuedJob>> snapshotAll() {
    Map<String, List<QueuedJob>> snapshot = new LinkedHashMap<>();
    queues.forEach(
        (topic, q) -> {
          List<QueuedJob> items = List.copyOf(q);
          if (!items.isEmpty()) {
            snapshot.put(topic, items);
          }
        });
    return snapshot;
  }

  private ConcurrentLinkedQueue<QueuedJob> queueFor(String topic) {
    return queues.computeIfAbsent(topic, t -> new ConcurrentLinkedQueue<>());
  }

  /**
   * Value object bọc {@link ActivatedJob} cùng metadata queue.
   *
   * @param lockDeadline deadline của Zeebe lock tại thời điểm enqueue. Dùng để {@link LockExtender}
   *     quyết định job nào cần renew.
   */
  public record QueuedJob(ActivatedJob job, Instant enqueuedAt, Instant lockDeadline) {

    public QueuedJob {
      Objects.requireNonNull(job, "job");
      Objects.requireNonNull(enqueuedAt, "enqueuedAt");
    }

    public Duration queuedFor() {
      return Duration.between(enqueuedAt, Instant.now());
    }
  }
}
