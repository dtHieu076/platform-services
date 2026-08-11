package com.reportplatform.core.reportdefinition.domain.model;

/**
 * Định dạng output cấu hình ở Report Definition (US-011). Enum LOCAL của
 * reportdefinition để KHÔNG import template.domain.model.OutputFormat (giữ ranh giới
 * bounded context). Giá trị đồng bộ với template.OutputFormat; so khớp qua .name().
 */
public enum OutputFormat {
    PDF, XLSX, XLS, DOCX, HTML, CSV
}
