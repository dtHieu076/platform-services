package com.workflowplatform.core.infrastructure.redis.cache;

import java.time.Duration;

/**
 * Generic short-lived cache used by features that need to avoid repeated DB
 * round-trips.
 */
public interface CacheService {

    <T> void set(String key, T value, Duration ttl);

    <T> T get(String key, Class<T> type);

    void evict(String key);

    /**
     * Tăng giá trị nguyên tử (Atomic Increment) của một khóa bộ đếm.
     * Tạo mới khóa với giá trị mặc định bằng 1 nếu chưa tồn tại.
     */
    Long increment(String key);

    /**
     * Thiết lập thời gian sống (TTL) động cho một khóa cụ thể.
     */
    void expire(String key, Duration ttl);
}
