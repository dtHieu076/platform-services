package com.reportplatform.core.job.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import java.util.UUID;

/**
 * US-012 S2 / B1: Consumer pin một version không dùng được (không tồn tại, hoặc là DRAFT).
 * Fail-loud thay vì fallback im lặng về PUBLISHED (tránh render nhầm version -> sai dữ liệu).
 * Là lỗi input của Consumer -> map 400.
 */
public class VersionNotPinnableException extends RuntimeException implements ValidationException {
    private static final String CODE = "REPORT_VERSION_NOT_PINNABLE";
    public VersionNotPinnableException(UUID definitionId, int versionNumber) {
        super("Không thể pin version " + versionNumber + " của definition " + definitionId
                + ": version không tồn tại hoặc chưa từng publish (đang DRAFT).");
    }
    @Override public String errorCode() { return CODE; }
}
