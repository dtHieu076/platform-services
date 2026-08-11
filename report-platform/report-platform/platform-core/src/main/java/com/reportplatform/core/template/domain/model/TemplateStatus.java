package com.reportplatform.core.template.domain.model;

/**
 * Vòng đời của cả Template (khác TemplateVersionStatus của từng version).
 *   ACTIVE    — dùng bình thường.
 *   INACTIVE  — tạm ẩn khỏi catalog/discovery, KHÔNG xoá.
 *   ARCHIVED  — lưu trữ vĩnh viễn (terminal), giữ để bảo toàn truy vết job cũ.
 * Transition: ACTIVE<->INACTIVE, (ACTIVE|INACTIVE)->ARCHIVED. ARCHIVED là cuối.
 */
public enum TemplateStatus {
    ACTIVE,
    INACTIVE,
    ARCHIVED;

    public boolean canTransitionTo(TemplateStatus next) {
        if (this == next) return false;
        return switch (this) {
            case ACTIVE   -> next == INACTIVE || next == ARCHIVED;
            case INACTIVE -> next == ACTIVE || next == ARCHIVED;
            case ARCHIVED -> false;
        };
    }
}
