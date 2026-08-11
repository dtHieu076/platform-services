package com.reportplatform.core.template.application.port.out;

/**
 * Port quét an toàn nội dung JRXML TRƯỚC khi lưu (US-007 S6).
 * Adapter phải parse với DTD/external-entity bị tắt (chống XXE) và từ chối
 * scriptlet/expression bị chặn theo whitelist.
 *
 * <p>Throw {@link com.reportplatform.core.template.domain.exception.UnsafeJrxmlContentException}
 * nếu phát hiện nội dung nguy hiểm.
 */
public interface JrxmlSecurityScannerPort {
    void scan(byte[] jrxmlContent);
}
