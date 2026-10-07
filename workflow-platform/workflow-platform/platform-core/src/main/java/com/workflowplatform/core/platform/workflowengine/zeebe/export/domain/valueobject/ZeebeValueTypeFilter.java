package com.workflowplatform.core.platform.workflowengine.zeebe.export.domain.valueobject;

import java.util.Locale;
import java.util.Set;

/**
 * Whitelist các Zeebe value type mà Platform thực sự cần persist vào shadow DB.
 *
 * <p>Mọi value type nằm ngoài whitelist sẽ bị drop ngay tại tầng ingest, trước khi vào queue, nhằm:
 *
 * <ul>
 *   <li>Giảm ~80% records (COMMAND, JOB_BATCH, DEPLOYMENT, PROCESS...);
 *   <li>Giảm tải connection pool;
 *   <li>Giảm kích thước queue và latency end-to-end.
 * </ul>
 *
 * <p>Danh sách này phải khớp với các {@code ZeebeExportRecordHandler} đã đăng ký. Nếu thêm handler
 * mới → bổ sung valueType tương ứng ở đây.
 */
public final class ZeebeValueTypeFilter {

  /** Các value type có handler và cần ghi vào DB. */
  private static final Set<String> HANDLED =
      Set.of("PROCESS_INSTANCE", "VARIABLE", "JOB", "INCIDENT", "USER_TASK");

  private ZeebeValueTypeFilter() {}

  /**
   * @return true nếu valueType cần được xử lý tiếp; false nếu nên drop sớm.
   */
  public static boolean isHandled(String valueType) {
    if (valueType == null || valueType.isBlank()) {
      return false;
    }
    return HANDLED.contains(valueType.trim().toUpperCase(Locale.ROOT));
  }

  public static Set<String> handledTypes() {
    return HANDLED;
  }
}
