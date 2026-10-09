package com.workflowplatform.sdk.api.exception;

import java.util.List;

public class PlatformAuthException extends PlatformException {

  private static final long serialVersionUID = 1L;

  /**
   * Lỗi xác thực/phân quyền từ Platform (HTTP 401 hoặc 403). Thường gặp với các errorCode:
   * INVALID_API_KEY, CREDENTIAL_EXPIRED, SERVICE_NOT_AUTHORIZED, ACCESS_DENIED.
   *
   * <p>Lưu ý: SDK KHÔNG bao giờ retry loại lỗi này. Circuit breaker coi đây là lỗi terminal và dừng
   * worker ngay, buộc operator cấp lại credential hợp lệ.
   */
  public PlatformAuthException(int httpStatus, String errorCode, String message) {
    super(httpStatus, errorCode, message, List.of());
  }
}
