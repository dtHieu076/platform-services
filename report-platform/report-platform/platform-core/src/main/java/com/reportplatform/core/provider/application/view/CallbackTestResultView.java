package com.reportplatform.core.provider.application.view;

/**
 * US-12: kết quả test callback.
 *  - reachable: endpoint có phản hồi HTTP không.
 *  - statusCode/responseTimeMs: nullable khi không reachable.
 *  - httpsWarning: true nếu URL không phải https (khuyến nghị https ở production).
 *  - message: mô tả ngắn cho Admin.
 */
public record CallbackTestResultView(
        String callbackUrl,
        boolean reachable,
        Integer statusCode,
        Long responseTimeMs,
        boolean httpsWarning,
        String message
) {}
