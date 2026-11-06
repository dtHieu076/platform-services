package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.partition;

/**
 * Jump Consistent Hash — thuật toán băm nhất quán của Lamping và Veach (Google, 2014).
 *
 * <p><b>Đặc điểm:</b>
 *
 * <ul>
 *   <li>O(log n) time, O(1) memory — không cần ring, không cần virtual nodes.
 *   <li>Load balancing rất tốt — bucket size lệch &lt; 1% khi n đủ lớn.
 *   <li>Khi tăng số bucket từ n → n+1, chỉ ~1/(n+1) key di chuyển.
 *   <li>Không hot spot, không avalanche.
 * </ul>
 *
 * <p><b>Ứng dụng trong pipeline:</b> dùng để (1) route record vào virtual shard theo routing key
 * (thường là {@code processInstanceKey}), và (2) route virtual shard vào physical shard. Vì
 * virtual shard count cố định (1024), chỉ physical shard count thay đổi runtime — Jump Hash đảm
 * bảo di chuyển key tối thiểu khi resize.
 *
 * <p><b>Tham khảo:</b> Lamping, J., &amp; Veach, E. (2014). A Fast, Minimal Memory, Consistent
 * Hash Algorithm.
 */
public final class JumpConsistentHash {

    /**
     * Multiplier cho LCG — hằng số từ paper gốc (Knuth's MMIX LCG). Không đổi.
     */
    private static final long JUMP_MULTIPLIER = 2862933555777941757L;

    private JumpConsistentHash() {
    }

    /**
     * Băm {@code key} vào một bucket trong khoảng {@code [0, numBuckets)}.
     *
     * @param key khóa cần băm
     * @param numBuckets số bucket, phải {@code >= 1}
     * @return bucket index trong {@code [0, numBuckets)}
     * @throws IllegalArgumentException nếu {@code numBuckets <= 0}
     */
    public static int hash(long key, int numBuckets) {
        if (numBuckets <= 0) {
            throw new IllegalArgumentException("numBuckets phải dương, hiện tại: " + numBuckets);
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
}