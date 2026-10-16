package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

/**
 * Jump Consistent Hash — thuật toán băm nhất quán của Lamping và Veach (Google, 2014).
 *
 * <p><b>Đặc điểm:</b>
 *
 * <ul>
 *   <li>O(log n) time, O(1) memory — không cần ring hay virtual nodes.
 *   <li>Load balancing rất tốt (bucket size lệch &lt; 1% với n đủ lớn).
 *   <li>Khi tăng số bucket từ n → n+1, chỉ ~1/(n+1) key di chuyển.
 *   <li>Không có hot spot, không có avalanche.
 * </ul>
 *
 * <p><b>Ứng dụng:</b> route record vào virtual shard và virtual shard vào physical shard. Vì vShard
 * cố định (1024), chỉ pShard thay đổi runtime — jump hash đảm bảo di chuyển tối thiểu.
 *
 * <p><b>Tham khảo:</b> Lamping, J., &amp; Veach, E. (2014). A Fast, Minimal Memory, Consistent Hash
 * Algorithm.
 */
public final class JumpConsistentHash {

  private static final long JUMP_MULTIPLIER = 2862933555777941757L;
  private static final double DOUBLE_UNIT = 0x1.0p-53;

  private JumpConsistentHash() {}

  /**
   * Băm {@code key} vào một bucket trong khoảng [0, numBuckets).
   *
   * @param key khóa cần băm
   * @param numBuckets số bucket, phải &gt;= 1
   * @return bucket index trong [0, numBuckets)
   */
  public static int hash(long key, int numBuckets) {
    if (numBuckets <= 0) {
      throw new IllegalArgumentException("numBuckets must be positive: " + numBuckets);
    }
    if (numBuckets == 1) {
      return 0;
    }

    long b = -1L;
    long j = 0L;
    while (j < numBuckets) {
      b = j;
      key = key * JUMP_MULTIPLIER + 1;
      j = (long) ((b + 1) * (double) (1L << 31) / (double) ((key >>> 33) + 1));
    }
    return (int) b;
  }

  /** Băm UUID vào bucket — dùng {@code mostSignificantBits} XOR {@code leastSignificantBits}. */
  public static int hash(java.util.UUID uuid, int numBuckets) {
    if (uuid == null) {
      return 0;
    }
    long mixed = uuid.getMostSignificantBits() ^ uuid.getLeastSignificantBits();
    return hash(mixed, numBuckets);
  }
}
