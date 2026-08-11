package com.reportplatform.core.reportdefinition.application.port.out;

/**
 * US-042 S3: chính sách xử lý field thừa (không có trong JRXML).
 *   strict = true  -> chặn cứng field thừa.
 *   strict = false -> cảnh báo mềm, cho publish nếu Admin xác nhận.
 * Đọc động từ platform_config (không cần deploy lại).
 */
public interface BindingPolicyPort {
    boolean strictBindingMode();
}
