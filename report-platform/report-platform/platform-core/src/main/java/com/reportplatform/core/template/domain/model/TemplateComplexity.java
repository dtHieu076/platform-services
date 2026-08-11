package com.reportplatform.core.template.domain.model;

/**
 * Độ phức tạp template — Admin gán THỦ CÔNG khi publish (US-009), dùng cho
 * thuật toán chọn channel AUTO (US-015). Không auto-detect.
 * Giá trị theo đặc tả US-009: LOW / MEDIUM / HIGH.
 */
public enum TemplateComplexity {
    LOW,
    MEDIUM,
    HIGH
}
