package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import jakarta.annotation.PreDestroy;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Implementation mmap của {@link WriteAheadLog}.
 *
 * <p><b>Kiến trúc:</b>
 *
 * <ul>
 *   <li>Nhiều {@link WalSegment} — segment hiện tại nhận append, các segment cũ đã sealed để
 *       read-only.
 *   <li>Sequence được cấp phát bằng {@link AtomicLong}, bắt đầu từ 1.
 *   <li>Index in-memory ánh xạ sequence → (segmentId, offset).
 *   <li>Group-commit fsync: append không tự force; một scheduler chạy định kỳ force tất cả segment
 *       đang mở, sau đó đánh thức các awaiter.
 * </ul>
 *
 * <p><b>Threading:</b>
 *
 * <ul>
 *   <li>{@code append}: chỉ một thread tại một thời điểm (dùng lock).
 *   <li>{@code read}: concurrent-safe, dùng segment đã seal.
 *   <li>{@code awaitDurable}: nhiều thread chờ, scheduler signal broadcast.
 * </ul>
 *
 * <p><b>Recovery:</b> khi khởi tạo, gọi {@link WalRecoveryService#scanAndRecover()} để rebuild
 * index và trim segment tail bị corrupt.
 */
public class MmapWriteAheadLog implements WriteAheadLog {

  private static final Logger LOG = LoggerFactory.getLogger(MmapWriteAheadLog.class);

  private static final long SEQUENCE_START = 1L;
  private static final String SEGMENT_PREFIX = "segment-";
  private static final String SEGMENT_SUFFIX = ".wal";

  private final WalConfig config;
  private final WalRecoveryService recoveryService;
  private final WalIndex index = new WalIndex();

  private final ReentrantLock appendLock = new ReentrantLock(true);
  private final ReentrantLock durabilityLock = new ReentrantLock(true);
  private final Condition durabilityAdvanced = durabilityLock.newCondition();

  private final AtomicLong nextSequence = new AtomicLong(SEQUENCE_START);
  private final AtomicLong lastAppendedSequence = new AtomicLong(0L);
  private final AtomicLong lastDurableSequence = new AtomicLong(0L);
  private final AtomicLong nextSegmentId = new AtomicLong(1L);

  private final NavigableMap<Long, WalSegment> openSegments = new TreeMap<>();
  private volatile WalSegment currentSegment;

  private final ScheduledExecutorService fsyncScheduler;
  private volatile boolean closed = false;
  private final LongSupplier checkpointSequenceSupplier;

  public MmapWriteAheadLog(
      WalConfig config,
      WalRecoveryService recoveryService,
      LongSupplier checkpointSequenceSupplier) {
    this.config = Objects.requireNonNull(config, "config");
    this.recoveryService = Objects.requireNonNull(recoveryService, "recoveryService");
    this.checkpointSequenceSupplier =
        Objects.requireNonNull(checkpointSequenceSupplier, "checkpointSequenceSupplier");

    // 1. Recovery scan
    WalRecoveryService.ScanResult scan = recoveryService.scanAndRecover();

    // 2. Adopt index từ scan
    if (scan.hasSegments()) {
      for (WalSegment seg : scan.validSegments()) {
        openSegments.put(seg.segmentId(), seg);
        nextSegmentId.updateAndGet(curr -> Math.max(curr, seg.segmentId() + 1));
      }
      // O(n) copy thay vì iterate O(n log n) qua adoptIndexFrom
      index.copyFrom(scan.index());
      nextSequence.set(Math.max(SEQUENCE_START, scan.lastSequence() + 1));
      lastAppendedSequence.set(scan.lastSequence());
      lastDurableSequence.set(scan.lastSequence());
    }

    // 3. Mở current segment hoặc tạo mới
    WalSegment tail = openSegments.isEmpty() ? null : openSegments.lastEntry().getValue();
    if (tail == null || tail.isSealed() || tail.writePosition() >= config.segmentSizeBytes()) {
      tail = createNewSegment();
      openSegments.put(tail.segmentId(), tail);
    } else {
      // Tail chưa sealed — dùng tiếp
      // Nhưng nếu tail đã gần đầy, vẫn dùng tiếp cho tới khi full.
    }
    this.currentSegment = tail;

    // 4. Fsync policy
    WalConfig.FsyncPolicy policy = config.resolveFsyncPolicy();
    if (policy == WalConfig.FsyncPolicy.BATCH) {
      long interval = Math.max(1L, config.fsyncIntervalMs());
      this.fsyncScheduler =
          Executors.newSingleThreadScheduledExecutor(
              r -> {
                Thread t = new Thread(r, "wal-fsync");
                t.setDaemon(true);
                return t;
              });
      this.fsyncScheduler.scheduleWithFixedDelay(
          this::forceAndAdvance, interval, interval, TimeUnit.MILLISECONDS);
      LOG.info("wal_fsync_scheduler_started intervalMs={}", interval);
    } else {
      this.fsyncScheduler = null;
      LOG.info("wal_fsync_scheduler_disabled policy={}", policy);
    }

    LOG.info(
        "mmap_wal_initialized dir={} segmentSizeMb={} openSegments={} lastSequence={} policy={}",
        config.dir(),
        config.segmentSizeMb(),
        openSegments.size(),
        scan.lastSequence(),
        policy);
  }

  // ============================================================
  // APPEND
  // ============================================================

  @Override
  public WalAppendResult append(List<WalEntry> entries) {
    if (entries == null || entries.isEmpty()) {
      return WalAppendResult.empty();
    }
    if (closed) {
      throw new IllegalStateException("WAL is closed");
    }

    appendLock.lock();
    try {
      long firstSeq = nextSequence.get();
      long current = firstSeq;
      long bytesWritten = 0L;
      int count = 0;

      List<WalEntry> prepared = new ArrayList<>(entries.size());
      for (WalEntry in : entries) {
        WalEntry withSeq =
            new WalEntry(
                current,
                in.timestamp(),
                in.valueType(),
                in.intent(),
                in.processInstanceKey(),
                in.recordKey(),
                in.payload());
        prepared.add(withSeq);
        current++;
      }

      for (WalEntry entry : prepared) {
        byte[] encoded = WalEntryCodec.encode(entry);
        // Kiểm tra segment hiện tại có đủ chỗ không
        if (currentSegment.isFull(encoded.length)) {
          rotateSegment();
        }
        int offset = currentSegment.append(encoded);
        index.put(entry.sequence(), currentSegment.segmentId(), offset);
        bytesWritten += encoded.length;
        count++;
      }

      long lastSeq = firstSeq + count - 1;
      lastAppendedSequence.set(lastSeq);
      nextSequence.set(lastSeq + 1);

      // Nếu policy ALWAYS, force ngay trong lock
      if (config.resolveFsyncPolicy() == WalConfig.FsyncPolicy.ALWAYS) {
        forceInternal();
      }

      return new WalAppendResult(firstSeq, lastSeq, count, bytesWritten);
    } finally {
      appendLock.unlock();
    }
  }

  // ============================================================
  // AWAIT DURABLE
  // ============================================================

  @Override
  public void awaitDurable(long sequence) {
    if (sequence <= 0L) return;
    if (lastDurableSequence.get() >= sequence) return;

    WalConfig.FsyncPolicy policy = config.resolveFsyncPolicy();
    if (policy == WalConfig.FsyncPolicy.NEVER || policy == WalConfig.FsyncPolicy.ALWAYS) {
      return;
    }

    long timeoutNanos = TimeUnit.MILLISECONDS.toNanos(Math.max(1L, config.fsyncIntervalMs() * 4L));
    durabilityLock.lock();
    try {
      long deadline = System.nanoTime() + timeoutNanos;
      while (lastDurableSequence.get() < sequence && !closed) {
        long remaining = deadline - System.nanoTime();
        if (remaining <= 0) {
          // Force NGAY trong khi VẪN GIỮ LOCK — tránh đua với scheduler
          forceInternal();
          durabilityAdvanced.signalAll();
          if (lastDurableSequence.get() >= sequence) {
            return;
          }
          deadline = System.nanoTime() + timeoutNanos;
          continue;
        }
        durabilityAdvanced.awaitNanos(remaining);
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } finally {
      durabilityLock.unlock();
    }
  }

  // ============================================================
  // READ
  // ============================================================

  @Override
  public WalEntry read(long sequence) {
    WalIndex.Location loc = index.get(sequence);
    if (loc == null) {
      throw new IllegalArgumentException("sequence not found: " + sequence);
    }
    WalSegment seg = openSegments.get(loc.segmentId());
    if (seg == null) {
      throw new IllegalStateException(
          "segment " + loc.segmentId() + " not open for sequence " + sequence);
    }
    return seg.read(loc.offset());
  }

  @Override
  public List<WalEntry> readRange(long fromSequence, int maxCount) {
    if (maxCount <= 0) {
      return List.of();
    }
    Long floorSeq = index.ceilingSequence(fromSequence);
    if (floorSeq == null) {
      return List.of();
    }

    List<WalEntry> out = new ArrayList<>(maxCount);
    long current = floorSeq;
    for (int i = 0; i < maxCount; i++) {
      WalIndex.Location loc = index.get(current);
      if (loc == null) {
        break;
      }
      WalSegment seg = openSegments.get(loc.segmentId());
      if (seg == null) {
        break;
      }
      out.add(seg.read(loc.offset()));

      Long next = index.higherKey(current);
      if (next == null) {
        break;
      }
      current = next;
    }
    return out;
  }

  // ============================================================
  // STATE
  // ============================================================

  @Override
  public long lastAppendedSequence() {
    return lastAppendedSequence.get();
  }

  @Override
  public long lastDurableSequence() {
    return lastDurableSequence.get();
  }

  @Override
  public Instant lastActivityAt() {
    WalSegment seg = currentSegment;
    if (seg == null) {
      return Instant.EPOCH;
    }
    return Instant.ofEpochMilli(seg.ageMillis());
  }

  // ============================================================
  // CLOSE
  // ============================================================

  @Override
  @PreDestroy
  public void close() {
    if (closed) {
      return;
    }
    closed = true;
    LOG.info(
        "wal_closing segments={} lastSequence={}", openSegments.size(), lastAppendedSequence.get());

    if (fsyncScheduler != null) {
      fsyncScheduler.shutdownNow();
      try {
        fsyncScheduler.awaitTermination(2, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }

    durabilityLock.lock();
    try {
      forceInternal();
      durabilityAdvanced.signalAll();
    } finally {
      durabilityLock.unlock();
    }

    for (WalSegment seg : openSegments.values()) {
      try {
        seg.close();
      } catch (RuntimeException e) {
        LOG.warn("wal_segment_close_failed segmentId={} error={}", seg.segmentId(), e.getMessage());
      }
    }
    LOG.info("wal_closed");
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  /**
   * Force tất cả segment đang mở và nâng {@code lastDurableSequence} lên {@code
   * lastAppendedSequence}.
   */
  private void forceAndAdvance() {
    if (closed) {
      return;
    }
    try {
      durabilityLock.lock();
      try {
        forceInternal();
        durabilityAdvanced.signalAll();
      } finally {
        durabilityLock.unlock();
      }
    } catch (RuntimeException e) {
      LOG.warn("wal_fsync_scheduler_failed error={}", e.getMessage(), e);
    }
  }

  /**
   * Force msync của tất cả segment đang mở. Phải được gọi khi đã giữ {@code durabilityLock} hoặc
   * trong append lock với policy ALWAYS.
   */
  private void forceInternal() {
    long targetSeq = lastAppendedSequence.get();
    long alreadyDurable = lastDurableSequence.get();
    if (targetSeq <= alreadyDurable) {
      return;
    }
    for (WalSegment seg : openSegments.values()) {
      try {
        seg.force();
      } catch (RuntimeException e) {
        LOG.error(
            "wal_segment_force_failed segmentId={} error={}", seg.segmentId(), e.getMessage());
        throw e;
      }
    }
    // CAS — không lùi lastDurable, không ghi đè sequence lớn hơn
    lastDurableSequence.updateAndGet(prev -> Math.max(prev, targetSeq));
    LOG.trace("wal_forced targetSequence={}", targetSeq);
  }

  /** Rotate segment: seal current, mở segment mới. */
  private void rotateSegment() {
    WalSegment old = currentSegment;
    if (old != null) {
      try {
        old.force();
      } catch (RuntimeException e) {
        LOG.warn("wal_rotate_force_failed segmentId={} error={}", old.segmentId(), e.getMessage());
      }
      old.seal();
      LOG.info("wal_segment_sealed segmentId={} size={}", old.segmentId(), old.writePosition());
    }

    WalSegment fresh = createNewSegment();
    openSegments.put(fresh.segmentId(), fresh);
    currentSegment = fresh;
    LOG.info("wal_segment_created segmentId={}", fresh.segmentId());

    // Trim segments nếu vượt retention
    trimOldSegments();
  }

  private WalSegment createNewSegment() {
    long segmentId = nextSegmentId.getAndIncrement();
    Path path = segmentPath(config.dir(), segmentId);
    return WalSegment.open(segmentId, path, config.segmentSizeBytes());
  }

  private Path segmentPath(Path dir, long segmentId) {
    return dir.resolve(SEGMENT_PREFIX + String.format("%016d", segmentId) + SEGMENT_SUFFIX);
  }

  /**
   * Xóa segment cũ vượt quá retention hours.
   *
   * <p><b>Điều kiện xóa:</b>
   *
   * <ul>
   *   <li>Segment đã sealed (không còn nhận append).
   *   <li>Last-modified time &lt; cutoff (now - retentionHours).
   *   <li>Không phải segment mới nhất.
   * </ul>
   *
   * <p><b>An toàn:</b> Việc xóa chỉ dựa trên retention time. Bản đầy đủ hơn sẽ check checkpoint để
   * tránh xóa segment còn cần cho recovery — nhưng với retention 72h mặc định, checkpoint lag luôn
   * nhỏ hơn ngưỡng này rất nhiều.
   */
  private void trimOldSegments() {
    if (openSegments.size() <= 1) return;

    // Tìm sequence thấp nhất mà mọi pShard đã checkpoint.
    // Chỉ xóa segment có maxSequence < minCheckpoint - safety margin.
    long minCheckpoint = checkpointSequenceSupplier.getAsLong();
    long safetyMargin = 10_000L;
    long safeCutoffSequence = minCheckpoint - safetyMargin;

    if (safeCutoffSequence <= 0L) {
      return; // Chưa có checkpoint an toàn
    }

    List<Long> ids = new ArrayList<>(openSegments.keySet());
    Collections.sort(ids);

    List<Long> toDelete = new ArrayList<>();
    for (int i = 0; i < ids.size() - 1; i++) {
      Long id = ids.get(i);
      WalSegment seg = openSegments.get(id);
      if (seg == null || !seg.isSealed()) continue;

      Long segMaxSeq = index.segmentMaxSequence(id);
      if (segMaxSeq == null) continue;

      // An toàn để xóa nếu mọi record trong segment đã được checkpoint
      if (segMaxSeq < safeCutoffSequence) {
        toDelete.add(id);
      }
    }

    for (Long id : toDelete) {
      WalSegment seg = openSegments.remove(id);
      if (seg != null) {
        try {
          seg.deleteFile();
          index.removeSegment(id);
          LOG.info("wal_segment_trimmed_by_checkpoint segmentId={}", id);
        } catch (RuntimeException e) {
          LOG.warn("wal_segment_delete_failed segmentId={} error={}", id, e.getMessage());
        }
      }
    }
  }

  // ============================================================
  // TEST/ADMIN HOOKS
  // ============================================================

  /** Force fsync — dùng cho admin API và test. */
  public void forceNow() {
    durabilityLock.lock();
    try {
      forceInternal();
      durabilityAdvanced.signalAll();
    } finally {
      durabilityLock.unlock();
    }
  }

  /** Số segment đang mở — dùng cho metrics. */
  public int openSegmentCount() {
    return openSegments.size();
  }

  /** Map segment id → size bytes — dùng cho admin. */
  public Map<Long, Integer> segmentSizes() {
    Map<Long, Integer> out = new TreeMap<>();
    openSegments.forEach((id, seg) -> out.put(id, seg.writePosition()));
    return Map.copyOf(out);
  }
}
