package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Index in-memory: sequence → (segmentId, offsetInSegment).
 *
 * <p>Sử dụng {@link ConcurrentSkipListMap} để hỗ trợ range query nhanh. Index được rebuild từ
 * segment scan lúc startup, sau đó được update tăng dần.
 *
 * <p><b>Bất biến:</b> mọi sequence trong index đều tồn tại trên disk. Ngược lại, có thể có sequence
 * trên disk chưa có trong index (crash giữa chừng) — recovery sẽ scan và bổ sung.
 */
public final class WalIndex {

  /** sequence → vị trí vật lý. */
  private final ConcurrentNavigableMap<Long, Location> index = new ConcurrentSkipListMap<>();

  private final Map<Long, Long> segmentMinSequence = new ConcurrentHashMap<>();
  private final Map<Long, Long> segmentMaxSequence = new ConcurrentHashMap<>();

  // ============================================================
  // WRITE
  // ============================================================

  public void put(long sequence, long segmentId, int offset) {
    index.put(sequence, new Location(segmentId, offset));
    segmentMinSequence.merge(segmentId, sequence, Math::min);
    segmentMaxSequence.merge(segmentId, sequence, Math::max);
  }

  public void removeSegment(long segmentId) {
    index.entrySet().removeIf(e -> e.getValue().segmentId() == segmentId);
    segmentMinSequence.remove(segmentId);
    segmentMaxSequence.remove(segmentId);
  }

  public void clear() {
    index.clear();
    segmentMinSequence.clear();
    segmentMaxSequence.clear();
  }

  /** Copy toàn bộ entry từ index khác — dùng cho recovery thay vì iterate O(n log n). */
  public void copyFrom(WalIndex source) {
    if (source == null) return;
    index.putAll(source.index);
    segmentMinSequence.putAll(source.segmentMinSequence);
    segmentMaxSequence.putAll(source.segmentMaxSequence);
  }

  // ============================================================
  // SINGLE LOOKUP
  // ============================================================

  public Location get(long sequence) {
    return index.get(sequence);
  }

  public boolean contains(long sequence) {
    return index.containsKey(sequence);
  }

  // ============================================================
  // NAVIGATION — key lookup
  // ============================================================

  public Long firstSequence() {
    return index.isEmpty() ? null : index.firstKey();
  }

  public Long lastSequence() {
    return index.isEmpty() ? null : index.lastKey();
  }

  /**
   * Trả về sequence lớn nhất ≤ {@code sequence}, hoặc null nếu không có. Tương đương {@code
   * NavigableMap.floorKey}.
   */
  public Long floorSequence(long sequence) {
    Map.Entry<Long, Location> e = index.floorEntry(sequence);
    return e == null ? null : e.getKey();
  }

  /**
   * Trả về sequence nhỏ nhất ≥ {@code sequence}, hoặc null nếu không có. Tương đương {@code
   * NavigableMap.ceilingKey}.
   */
  public Long ceilingSequence(long sequence) {
    Map.Entry<Long, Location> e = index.ceilingEntry(sequence);
    return e == null ? null : e.getKey();
  }

  /**
   * Trả về sequence nhỏ nhất > {@code sequence}, hoặc null nếu không có. Tương đương {@code
   * NavigableMap.higherKey}.
   *
   * <p><b>Dùng bởi:</b> {@code MmapWriteAheadLog.readRange()} để iterate chuỗi sequence liên tiếp.
   */
  public Long higherKey(long sequence) {
    return index.higherKey(sequence);
  }

  /**
   * Trả về sequence lớn nhất < {@code sequence}, hoặc null nếu không có. Tương đương {@code
   * NavigableMap.lowerKey}.
   */
  public Long lowerKey(long sequence) {
    return index.lowerKey(sequence);
  }

  // ============================================================
  // NAVIGATION — entry lookup (trả về Location)
  // ============================================================

  public Map.Entry<Long, Location> floorEntry(long sequence) {
    return index.floorEntry(sequence);
  }

  public Map.Entry<Long, Location> ceilingEntry(long sequence) {
    return index.ceilingEntry(sequence);
  }

  public Map.Entry<Long, Location> higherEntry(long sequence) {
    return index.higherEntry(sequence);
  }

  public Map.Entry<Long, Location> lowerEntry(long sequence) {
    return index.lowerEntry(sequence);
  }

  // ============================================================
  // SEGMENT LOOKUP
  // ============================================================

  /** Trả về segmentId của sequence, hoặc null nếu không tồn tại. */
  public Long segmentIdForSequence(long sequence) {
    Location loc = index.get(sequence);
    return loc == null ? null : loc.segmentId();
  }

  public Set<Long> segmentIds() {
    return Set.copyOf(segmentMinSequence.keySet());
  }

  public Long segmentMinSequence(long segmentId) {
    return segmentMinSequence.get(segmentId);
  }

  public Long segmentMaxSequence(long segmentId) {
    return segmentMaxSequence.get(segmentId);
  }

  // ============================================================
  // SIZE
  // ============================================================

  public long size() {
    return index.size();
  }

  public boolean isEmpty() {
    return index.isEmpty();
  }

  // ============================================================
  // RESULT TYPE
  // ============================================================

  /** Vị trí vật lý của một entry. */
  public record Location(long segmentId, int offset) {}
}
