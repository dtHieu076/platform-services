package com.workflowplatform.sdk.spring.logging;

import com.workflowplatform.sdk.api.transport.CorrelationContext;
import org.slf4j.MDC;

/**
 * Vấn đề nó giải quyết: SDK core (trong api/CorrelationContext) dùng ThreadLocal — zero-dependency.
 * Nhưng Logback pattern (trong logback-spring.xml) render %X{sdk.correlationId} — đọc từ MDC.
 * ThreadLocal và MDC không tự đồng bộ với nhau.
 *
 * <p>Class này là cầu nối
 */
public final class MdcCorrelationInterceptor {

  private MdcCorrelationInterceptor() {
    // Utility — chỉ tạo instance để Spring giữ bean cho mục đích override/replace.
  }

  /**
   * Factory cho {@code PlatformAutoConfiguration}; trả instance mới để không leak state giữa test
   * context.
   */
  public static MdcCorrelationInterceptor create() {
    return new MdcCorrelationInterceptor();
  }

  // --- Enter / Exit ---

  /**
   * Copy giá trị hiện tại của {@link CorrelationContext} (nếu có) vào MDC dưới key {@link
   * CorrelationContext#MDC_KEY}. Idempotent — gọi nhiều lần vẫn an toàn, chỉ ghi đè bằng giá trị
   * hiện tại.
   */
  public static void enter() {
    String cid = CorrelationContext.current();
    if (cid != null) {
      MDC.put(CorrelationContext.MDC_KEY, cid);
    } else {
      MDC.remove(CorrelationContext.MDC_KEY);
    }
  }

  /** Xoá entry MDC. Gọi trong finally tương ứng với mỗi {@link #enter()}. */
  public static void exit() {
    MDC.remove(CorrelationContext.MDC_KEY);
  }
}
