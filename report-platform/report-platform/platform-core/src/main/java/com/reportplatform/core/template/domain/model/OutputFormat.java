package com.reportplatform.core.template.domain.model;

/**
 * Định dạng output mà template hỗ trợ.
 * 1 template có thể hỗ trợ nhiều format (VD PDF + XLSX).
 */
public enum OutputFormat {
    PDF,
    XLSX,
    XLS,
    DOCX,
    HTML,
    CSV
}
