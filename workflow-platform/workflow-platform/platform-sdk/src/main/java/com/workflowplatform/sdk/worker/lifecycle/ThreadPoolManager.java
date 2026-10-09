package com.workflowplatform.sdk.worker.lifecycle;

import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fixed thread pool kích thước maxJobsActive thread, track số job đang chạy qua AtomicInteger.
 * availableCapacity() = max - active dùng cho backpressure. Có initiateShutdown(),
 * awaitTermination(), forceShutdown().
 */
public final class ThreadPoolManager implements AutoCloseable {

  private static final Logger LOG = LoggerFactory.getLogger(ThreadPoolManager.class);

  private final String workerId;
  private final int maxJobsActive;
  private final ExecutorService executor;
  private final AtomicInteger activeJobs = new AtomicInteger(0);

  public ThreadPoolManager(String workerId, int maxJobsActive) {
    this.workerId = Objects.requireNonNull(workerId, "workerId must not be null");
    if (maxJobsActive <= 0) {
      throw new IllegalArgumentException("maxJobsActive must be positive, got: " + maxJobsActive);
    }
    this.maxJobsActive = maxJobsActive;
    this.executor =
        Executors.newFixedThreadPool(maxJobsActive, namingFactory("sdk-worker-" + workerId));
  }

  // --- Backpressure counter ---

  public int getActiveJobs() {
    return activeJobs.get();
  }

  public int getMaxJobsActive() {
    return maxJobsActive;
  }

  /** Số job nên fetch ở vòng kế tiếp; trả 0 khi pool đã đầy thì caller skip fetch. */
  public int availableCapacity() {
    int active = activeJobs.get();
    return Math.max(0, maxJobsActive - active);
  }

  // --- Submit ---

  /**
   * Submit task xử lý job, tăng counter active lên 1 cách atomic. Task phải tự gọi {@link
   * #jobFinished()} trong finally để counter luôn giảm — {@link JobDispatcher} lo việc này.
   */
  public void submit(Runnable task) {
    Objects.requireNonNull(task, "task must not be null");
    activeJobs.incrementAndGet();
    try {
      executor.submit(task);
    } catch (RuntimeException ex) {
      activeJobs.decrementAndGet();
      throw ex;
    }
  }

  /** Gọi bởi finally của dispatcher sau mỗi lần handler chạy xong. An toàn khi gọi trùng. */
  public void jobFinished() {
    int after = activeJobs.decrementAndGet();
    if (after < 0) {
      LOG.warn("worker={} — activeJobs went negative ({}); resetting to 0", workerId, after);
      activeJobs.set(0);
    }
  }

  // --- Shutdown ---

  public ExecutorService getExecutor() {
    return executor;
  }

  /**
   * Báo executor ngừng nhận task mới nhưng để task đang chạy hoàn tất. Non-blocking — muốn chờ thật
   * thì dùng {@link #awaitTermination(long, TimeUnit)}.
   */
  public void initiateShutdown() {
    executor.shutdown();
  }

  public boolean awaitTermination(long timeout, TimeUnit unit) throws InterruptedException {
    return executor.awaitTermination(timeout, unit);
  }

  /** Hủy task còn lại bằng interrupt(). Gọi bởi {@link GracefulShutdown} khi hết hạn drain. */
  public void forceShutdown() {
    executor.shutdownNow();
  }

  @Override
  public void close() {
    // Tiện dụng best-effort — GracefulShutdown mới là bên điều phối shutdown thật.
    if (!executor.isShutdown()) {
      executor.shutdownNow();
    }
  }

  // --- Đặt tên thread ---

  private static ThreadFactory namingFactory(String prefix) {
    AtomicInteger counter = new AtomicInteger(1);
    return runnable -> {
      Thread t = new Thread(runnable, prefix + "-" + counter.getAndIncrement());
      t.setDaemon(false);
      return t;
    };
  }
}
