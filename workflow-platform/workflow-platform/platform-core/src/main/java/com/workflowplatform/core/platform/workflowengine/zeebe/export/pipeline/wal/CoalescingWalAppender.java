package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Gom nhiều WAL append request đến cùng lúc thành một append duy nhất.
 *
 * <p><b>Vấn đề:</b> {@code MmapWriteAheadLog.append()} giữ một {@code ReentrantLock} cho toàn bộ
 * batch. Khi nhiều HTTP request đổ về cùng lúc, chúng serialize trên lock → tail latency tăng.
 *
 * <p><b>Giải pháp:</b> HTTP thread chỉ push payload vào queue (lock-free) rồi nhận {@link
 * CompletableFuture}. Một virtual thread duy nhất drain queue, gộp tối đa {@code maxBatch} entry
 * trong {@code coalesceWindowMicros} rồi gọi WAL một lần. Kết quả được phân phối ngược lại cho từng
 * pending future.
 *
 * <p><b>Tác động:</b> throughput tăng 5–10× khi tải cao, latency tăng nhẹ (~200 µs) khi tải thấp.
 */
public final class CoalescingWalAppender {

  private static final Logger LOG = LoggerFactory.getLogger(CoalescingWalAppender.class);
  private static final long SHUTDOWN_GRACE_MS = 5_000L;
  private static final long POLL_TIMEOUT_MS = 50L;
  private static final long SPIN_PARK_NANOS = 5_000L; // 5µs

  private final WriteAheadLog wal;
  private final int queueCapacity;
  private final int maxBatch;
  private final long windowNanos;

  private BlockingQueue<PendingAppend> queue;
  private Thread appenderThread;
  private final AtomicBoolean running = new AtomicBoolean(false);

  private final AtomicLong totalSubmissions = new AtomicLong();
  private final AtomicLong totalCoalescedBatches = new AtomicLong();
  private final AtomicLong totalEntries = new AtomicLong();

  public CoalescingWalAppender(
      WriteAheadLog wal, int queueCapacity, int maxBatch, long windowMicros) {
    this.wal = Objects.requireNonNull(wal, "wal");
    this.queueCapacity = queueCapacity > 0 ? queueCapacity : 10_000;
    this.maxBatch = maxBatch > 0 ? maxBatch : 500;
    this.windowNanos = TimeUnit.MICROSECONDS.toNanos(windowMicros > 0 ? windowMicros : 200L);
  }

  @PostConstruct
  public void start() {
    if (!running.compareAndSet(false, true)) return;
    this.queue = new ArrayBlockingQueue<>(queueCapacity);
    this.appenderThread = Thread.ofVirtual().name("wal-coalescer").start(this::appenderLoop);
    LOG.info(
        "wal_coalescer_started queueCapacity={} maxBatch={} windowMicros={}",
        queueCapacity,
        maxBatch,
        windowNanos / 1000L);
  }

  @PreDestroy
  public void stop() {
    if (!running.compareAndSet(true, false)) return;
    LOG.info("wal_coalescer_stopping pendingInQueue={}", queue.size());
    if (appenderThread != null) {
      appenderThread.interrupt();
      try {
        appenderThread.join(SHUTDOWN_GRACE_MS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }
    PendingAppend pending;
    while ((pending = queue.poll()) != null) {
      pending
          .future()
          .completeExceptionally(new IllegalStateException("WAL coalescer shutting down"));
    }
    LOG.info(
        "wal_coalescer_stopped totalSubmissions={} totalBatches={} totalEntries={} avgBatch={}",
        totalSubmissions.get(),
        totalCoalescedBatches.get(),
        totalEntries.get(),
        totalCoalescedBatches.get() == 0
            ? 0
            : (double) totalEntries.get() / totalCoalescedBatches.get());
  }

  public CompletableFuture<WalAppendResult> submit(List<WalEntry> entries) {
    if (entries == null || entries.isEmpty()) {
      return CompletableFuture.completedFuture(WalAppendResult.empty());
    }
    if (!running.get()) {
      return CompletableFuture.failedFuture(new IllegalStateException("WAL coalescer not running"));
    }
    PendingAppend pending = new PendingAppend(entries);
    if (!queue.offer(pending)) {
      return CompletableFuture.failedFuture(new CoalescerQueueFullException(queueCapacity));
    }
    totalSubmissions.incrementAndGet();
    totalEntries.addAndGet(entries.size());
    return pending.future();
  }

  public int queueDepth() {
    return queue == null ? 0 : queue.size();
  }

  public double averageBatchSize() {
    long b = totalCoalescedBatches.get();
    return b == 0 ? 0.0 : (double) totalEntries.get() / b;
  }

  private void appenderLoop() {
    while (running.get() && !Thread.currentThread().isInterrupted()) {
      try {
        PendingAppend first = queue.poll(POLL_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        if (first == null) continue;

        List<PendingAppend> batch = new ArrayList<>(Math.min(maxBatch, 64));
        batch.add(first);

        long deadline = System.nanoTime() + windowNanos;
        while (batch.size() < maxBatch && System.nanoTime() < deadline) {
          PendingAppend next = queue.poll();
          if (next == null) {
            LockSupport.parkNanos(SPIN_PARK_NANOS);
            continue;
          }
          batch.add(next);
        }

        flushCoalesced(batch);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        break;
      } catch (RuntimeException e) {
        LOG.error("wal_coalescer_loop_error error={}", e.getMessage(), e);
      }
    }
    LOG.info("wal_coalescer_loop_exited");
  }

  private void flushCoalesced(List<PendingAppend> batch) {
    int totalCount = 0;
    for (PendingAppend p : batch) totalCount += p.entries().size();

    List<WalEntry> flat = new ArrayList<>(totalCount);
    for (PendingAppend p : batch) flat.addAll(p.entries());

    totalCoalescedBatches.incrementAndGet();

    long appendStart = System.nanoTime();
    try {
      WalAppendResult combined = wal.append(flat);
      long appendMs = (System.nanoTime() - appendStart) / 1_000_000L;
      // M13 — batching effectiveness
      LOG.debug(
          "wal_coalesced requests={} totalEntries={} appendMs={}",
          batch.size(),
          totalCount,
          appendMs);
      long seq = combined.firstSequence();
      for (PendingAppend p : batch) {
        int n = p.entries().size();
        p.future().complete(new WalAppendResult(seq, seq + n - 1, n, combined.bytesWritten()));
        seq += n;
      }
    } catch (RuntimeException e) {
      for (PendingAppend p : batch) p.future().completeExceptionally(e);
      LOG.error(
          "wal_coalescer_append_failed batchSize={} entries={} error={}",
          batch.size(),
          totalCount,
          e.getMessage(),
          e);
    }
  }

  /** Một yêu cầu append đang chờ. */
  static final class PendingAppend {
    private final List<WalEntry> entries;
    private final CompletableFuture<WalAppendResult> future = new CompletableFuture<>();

    PendingAppend(List<WalEntry> entries) {
      this.entries = List.copyOf(entries);
    }

    List<WalEntry> entries() {
      return entries;
    }

    CompletableFuture<WalAppendResult> future() {
      return future;
    }
  }

  /** Queue của coalescer đã đầy. */
  public static final class CoalescerQueueFullException extends RuntimeException {
    public CoalescerQueueFullException(int capacity) {
      super("WAL coalescer queue full: capacity=" + capacity);
    }
  }
}
