package com.reportplatform.core.job.domain.model;

/**
 * Định dạng output job yêu cầu. Bản sao (snapshot enum) trong job context —
 * KHÔNG import template.domain.OutputFormat (cross-context).
 */
public enum OutputFormat {
    PDF, XLSX, XLS, DOCX, HTML, CSV
}
