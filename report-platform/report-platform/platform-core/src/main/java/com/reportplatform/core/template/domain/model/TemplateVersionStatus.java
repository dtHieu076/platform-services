package com.reportplatform.core.template.domain.model;

/**
 * Vòng đời 1 version template. Dùng chung ngôn ngữ với ReportDefinitionVersion:
 *   DRAFT     — vừa upload, chưa publish (US-007). Có thể publish/archive.
 *   PUBLISHED — version đang dùng chính thức (US-009). Bất biến: tối đa 1 PUBLISHED/template.
 *   ARCHIVED  — đã ngừng dùng (tương đương "DEPRECATED" trong đặc tả); job cũ vẫn tham chiếu snapshot được.
 */
public enum TemplateVersionStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    public boolean canTransitionTo(TemplateVersionStatus next) {
        if (this == next) return false;
        return switch (this) {
            case DRAFT     -> next == PUBLISHED || next == ARCHIVED;
            case PUBLISHED -> next == ARCHIVED;
            case ARCHIVED  -> false;
        };
    }
    public boolean isMutable() { return this == DRAFT; }
    public boolean isUsableForNewJobs() { return this == PUBLISHED; }
}
