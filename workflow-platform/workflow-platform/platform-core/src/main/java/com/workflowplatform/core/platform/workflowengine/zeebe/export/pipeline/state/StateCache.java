package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.state;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/**
 * Cache cho state của một pShard.
 *
 * <p><b>Vai trò:</b> giảm RocksDB read trong reducer. Reducer thường đọc state để check idempotency
 * rồi mới ghi — nếu state đã có trong cache, tiết kiệm 30–80µs mỗi lần.
 *
 * <p><b>Coherency:</b> cache được update đồng thời với WriteBatch qua method {@link
 * PShardStateStore#put(KeySpace, long, Object, org.rocksdb.WriteBatch)}. Nếu batch commit fail,
 * caller (BatchProcessingService) gọi {@link #clear()} để tránh stale entries.
 *
 * <p><b>Không dùng cho checkpoint:</b> checkpoint đọc/ghi trực tiếp RocksDB vì tần suất thấp và
 * không cần cache.
 *
 * <p><b>Bounded:</b> cả maxSize và maxWeight đều được enforce. Entry vượt maxWeight sẽ bị evict sớm
 * theo thuật toán W-TinyLFU của Caffeine.
 */
public final class StateCache {

  private final Cache<String, Object> cache;
  private final boolean statsEnabled;

  public StateCache(StateCacheConfig config) {
    Objects.requireNonNull(config, "config");

    this.statsEnabled = Boolean.TRUE.equals(config.recordStats());

    // Caffeine không cho dùng đồng thời maximumSize và maximumWeight.
    // Giữ ý đồ "bounded theo cả số entry và tổng byte" bằng cách:
    //  - maximumWeight = tổng byte tối đa
    //  - weigher trả về max(estimatedBytes, minWeightPerEntry), trong đó
    //    minWeightPerEntry = maxWeightBytes / maxSizeEntries
    //  Nhờ đó:
    //    - Entry nhỏ  → weight bị floor → số entry bị chặn ở maxSizeEntries
    //    - Entry lớn  → actual size thắng → tổng byte bị chặn ở maxWeightBytes
    long maxWeight = config.maxWeightBytes();
    long maxEntries = Math.max(1L, config.maxSizeEntries());
    int minWeightPerEntry = (int) Math.max(1L, maxWeight / maxEntries);

    Caffeine<Object, Object> builder =
        Caffeine.newBuilder()
            .maximumWeight(maxWeight)
            .expireAfterWrite(Duration.ofSeconds(config.ttlSeconds()))
            .scheduler(com.github.benmanes.caffeine.cache.Scheduler.systemScheduler())
            .weigher((key, value) -> Math.max(estimateSize(value), minWeightPerEntry));

    if (statsEnabled) {
      builder.recordStats();
    }

    this.cache = builder.build();
  }

  // ============================================================
  // PUBLIC
  // ============================================================

  public Optional<Object> get(KeySpace ks, long key) {
    return Optional.ofNullable(cache.getIfPresent(cacheKey(ks, key)));
  }

  public void put(KeySpace ks, long key, Object value) {
    if (value == null) {
      cache.invalidate(cacheKey(ks, key));
    } else {
      cache.put(cacheKey(ks, key), value);
    }
  }

  public void invalidate(KeySpace ks, long key) {
    cache.invalidate(cacheKey(ks, key));
  }

  /** Xóa toàn bộ cache. Gọi khi batch commit fail — tránh state bị stale. */
  public void clear() {
    cache.invalidateAll();
  }

  public long estimatedSize() {
    return cache.estimatedSize();
  }

  public Optional<CacheStats> stats() {
    return statsEnabled ? Optional.of(cache.stats()) : Optional.empty();
  }

  /** Put value với raw cache key (không phải long). */
  public void putRaw(KeySpace ks, String rawKeyHex, Object value) {
    if (value == null) {
      cache.invalidate(ks.cfName() + ":" + rawKeyHex);
    } else {
      cache.put(ks.cfName() + ":" + rawKeyHex, value);
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private static String cacheKey(KeySpace ks, long key) {
    // String vì Caffeine typed theo Object — build key dạng "JOB:12345"
    return ks.cfName() + ':' + key;
  }

  /**
   * Ước lượng kích thước object để làm weight.
   *
   * <p>Không dùng sizeof — chỉ cần tương đối đúng. Base overhead của 1 Java object ~40 byte, mỗi
   * field primitive ~8 byte, mỗi field String ~50 byte + length×2. Với record 20 field, ước lượng
   * ~500–1000 byte.
   *
   * <p>Nếu sau này cần chính xác, đổi sang công cụ như java-sizeof.
   */
  private static int estimateSize(Object value) {
    if (value == null) return 1;
    // Base overhead
    int size = 256;
    // Reflection-based estimate quá chậm trong weigher — dùng heuristic:
    // đa số state record có 15–25 field, mỗi field ~16 byte trung bình.
    // Đây là approximation an toàn (thiên về over-estimate).
    Class<?> cls = value.getClass();
    if (cls.isRecord()) {
      size += cls.getRecordComponents().length * 32;
    } else {
      size += 20 * 32;
    }
    return size;
  }
}
