package com.workflowplatform.sdk.api;

import java.util.UUID;

/**
 * Lưu trữ ThreadLocal cho Correlation ID — mã định danh xuyên suốt mọi log line, HTTP call và Zeebe
 * command trong một luồng nghiệp vụ (US-070).
 *
 * <p>SDK đọc {@link #current()} ở 3 nơi: - HTTP call ra Platform: tự gắn header X-Correlation-Id. -
 * Vòng lặp fetch job: gắn vào mỗi Job qua Job#getCorrelationId(). - CompleteJobRequest: tự merge
 * vào biến với key "correlationId" để bước BPMN tiếp theo kế thừa (US-070 Scenario 5).
 *
 * <p>Cách dùng ĐÚNG — luôn dùng try-with-resources: try (var scope =
 * CorrelationContext.set("abc-xyz-123")) { handleJob(job); } // Tự động xoá khi ra khỏi block, kể
 * cả khi có exception.
 *
 * <p>Cách dùng SAI — quên close() sẽ rò rỉ sang job kế tiếp trên thread pool.
 *
 * <p>Truyền giá trị qua thread khác: ThreadLocal KHÔNG tự kế thừa. Phải capture giá trị ở thread
 * gọi rồi set lại ở thread worker.
 *
 * <p>Không phụ thuộc logging framework (không dùng SLF4J MDC). Adapter trong platform-sdk-spring sẽ
 * mirror sang MDC với key "sdk.correlationId".
 *
 * <p>Class này không thể khởi tạo instance.
 */
public final class CorrelationContext {

  /** Key MDC được adapter platform-sdk-spring mirror sang. */
  public static final String MDC_KEY = "sdk.correlationId";

  /** Tên HTTP header để propagate correlation ID sang Platform. */
  public static final String HEADER_NAME = "X-Correlation-Id";

  // ThreadLocal giữ giá trị correlation ID cho thread hiện tại.
  private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

  private CorrelationContext() {
    // Không cho tạo instance.
  }

  // -----------------------------------------------------------------
  // Đọc giá trị
  // -----------------------------------------------------------------

  /** Trả về correlation ID hiện tại của thread, hoặc null nếu chưa set. */
  public static String current() {
    return HOLDER.get();
  }

  /** Trả về correlation ID hiện tại, nếu không có thì trả về fallback. */
  public static String currentOr(String fallback) {
    String value = HOLDER.get();
    return value != null ? value : fallback;
  }

  // -----------------------------------------------------------------
  // Ghi giá trị (có scope)
  // -----------------------------------------------------------------

  /**
   * Gán correlation ID vào thread hiện tại, trả về Scope BẮT BUỘC phải close() để khôi phục giá trị
   * trước đó.
   *
   * <p>Hỗ trợ lồng nhau (nested): đóng scope trong sẽ khôi phục giá trị của scope ngoài.
   *
   * @param correlationId giá trị mới; có thể null
   * @return Scope cần close; KHÔNG được bỏ qua giá trị trả về
   */
  public static Scope set(String correlationId) {
    String previous = HOLDER.get(); // lưu giá trị cũ
    HOLDER.set(correlationId); // gán giá trị mới
    return new Scope(previous); // trả về scope để khôi phục sau
  }

  /**
   * Đảm bảo có correlation ID trên thread hiện tại. Nếu đã có → giữ nguyên, trả về scope no-op. Nếu
   * chưa có → sinh UUID mới và gán.
   */
  public static Scope setIfAbsent() {
    return setIfAbsent(UUID.randomUUID().toString());
  }

  /** Đảm bảo có correlation ID; nếu chưa có thì dùng giá trị fallback. */
  public static Scope setIfAbsent(String fallback) {
    String existing = HOLDER.get();
    if (existing != null) {
      // Đã có sẵn → scope no-op, close() sẽ khôi phục đúng giá trị này.
      return new Scope(existing);
    }
    HOLDER.set(fallback);
    return new Scope(null);
  }

  // -----------------------------------------------------------------
  // Helper chỉ dùng cho test
  // -----------------------------------------------------------------

  /**
   * Xoá correlation ID khỏi thread hiện tại. KHÔNG gọi trong production — chỉ dùng cho unit test để
   * đảm bảo trạng thái sạch trước mỗi test.
   */
  public static void clearForTesting() {
    HOLDER.remove();
  }

  // -----------------------------------------------------------------
  // Scope — handle khôi phục giá trị cũ
  // -----------------------------------------------------------------

  /**
   * Handle trả về bởi {@link #set(String)}, khôi phục correlation ID trước đó khi close().
   *
   * <p>Lưu ý: - KHÔNG thread-safe: phải close trên đúng thread đã mở scope. - Có thể close nhiều
   * lần — lần sau là no-op.
   */
  public static final class Scope implements AutoCloseable {

    private final String previous; // giá trị cần khôi phục khi close
    private boolean closed; // cờ chống close trùng lặp

    Scope(String previous) {
      this.previous = previous;
      this.closed = false;
    }

    /** Khôi phục giá trị cũ. Idempotent (gọi nhiều lần vẫn an toàn). */
    @Override
    public void close() {
      if (closed) {
        return; // đã close rồi → bỏ qua
      }
      closed = true;
      if (previous == null) {
        HOLDER.remove(); // trước đó chưa có gì → xoá hẳn
      } else {
        HOLDER.set(previous); // khôi phục giá trị trước đó
      }
    }
  }
}
