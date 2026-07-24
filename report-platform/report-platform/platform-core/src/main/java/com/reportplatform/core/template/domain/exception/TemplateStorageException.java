package com.reportplatform.core.template.domain.exception;

/**
 * Không phải marker exception cụ thể (đây là I/O error).
 * GlobalExceptionHandler map qua fallback → 500.
 */
public class TemplateStorageException extends RuntimeException {
    public TemplateStorageException(String message, Throwable cause) { super(message, cause); }
    public TemplateStorageException(String message) { super(message); }
}
