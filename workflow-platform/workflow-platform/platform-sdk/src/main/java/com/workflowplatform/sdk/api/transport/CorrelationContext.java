package com.workflowplatform.sdk.api.transport;

import java.util.UUID;

/**
 * ThreadLocal lưu Correlation ID — mã định danh xuyên suốt log, HTTP call và Zeebe command trong
 * một luồng nghiệp vụ
 */
public final class CorrelationContext {

  public static final String MDC_KEY = "sdk.correlationId";
  public static final String HEADER_NAME = "X-Correlation-Id";
  private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

  private CorrelationContext() {}

  // --- Đọc giá trị ---

  public static String current() {
    return HOLDER.get();
  }

  public static String currentOr(String fallback) {
    String value = HOLDER.get();
    return value != null ? value : fallback;
  }

  // --- Ghi giá trị (có scope) ---

  public static Scope set(String correlationId) {
    String previous = HOLDER.get();
    HOLDER.set(correlationId);
    return new Scope(previous);
  }

  /** Đảm bảo có correlation ID trên thread: đã có thì giữ nguyên, chưa có thì sinh UUID mới. */
  public static Scope setIfAbsent() {
    return setIfAbsent(UUID.randomUUID().toString());
  }

  /** Đảm bảo có correlation ID: đã có thì giữ nguyên, chưa có thì dùng fallback. */
  public static Scope setIfAbsent(String fallback) {
    String existing = HOLDER.get();
    if (existing != null) {
      return new Scope(existing);
    }
    HOLDER.set(fallback);
    return new Scope(null);
  }

  // --- Helper chỉ dùng cho test ---

  /** Xoá correlation ID khỏi thread hiện tại. KHÔNG gọi trong production. */
  public static void clearForTesting() {
    HOLDER.remove();
  }

  // --- Scope — handle khôi phục giá trị cũ ---

  /**
   * Handle trả về bởi {@link #set(String)}, khôi phục correlation ID trước đó khi close(). KHÔNG
   * thread-safe: phải close trên đúng thread đã mở scope. Có thể close nhiều lần — lần sau là
   * no-op.
   */
  public static final class Scope implements AutoCloseable {

    private final String previous;
    private boolean closed;

    Scope(String previous) {
      this.previous = previous;
      this.closed = false;
    }

    /** Khôi phục giá trị cũ. Idempotent (gọi nhiều lần vẫn an toàn). */
    @Override
    public void close() {
      if (closed) {
        return;
      }
      closed = true;
      if (previous == null) {
        HOLDER.remove();
      } else {
        HOLDER.set(previous);
      }
    }
  }
}
