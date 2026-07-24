package com.reportplatform.core.reportdefinition.domain.model;

/**
 * Ước lượng độ phức tạp của template — do admin đánh giá khi tạo definition.
 * Job service dùng khi mode = AUTO để quyết định SYNC/ASYNC.
 *
 * SIMPLE  — 1-2 subreport, ít data → thường SYNC
 * MEDIUM  — vài subreport, data trung bình → tùy threshold
 * COMPLEX — nhiều subreport, data lớn → thường ASYNC
 */
public enum TemplateComplexity {
    SIMPLE,
    MEDIUM,
    COMPLEX
}
