package com.reportplatform.core.reportdefinition.domain.exception;

import com.reportplatform.core.shared.domain.exception.ValidationException;
import java.util.UUID;

/** US-011 S3: Provider gán không hợp lệ (không tồn tại hoặc khác tenant). */
public class ProviderNotValidException extends RuntimeException implements ValidationException {
    private static final String CODE = "DEFINITION_PROVIDER_NOT_VALID";
    public ProviderNotValidException(UUID providerId, String reason) {
        super("Provider không hợp lệ (" + providerId + "): " + reason);
    }
    @Override public String errorCode() { return CODE; }
}
