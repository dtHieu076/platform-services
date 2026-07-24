package com.reportplatform.core.reportdefinition.domain.model;

/**
 * Trạng thái vòng đời của 1 version.
 * DRAFT     — vừa tạo, có thể sửa params + publish
 * PUBLISHED — đang dùng cho job mới, không sửa được
 * ARCHIVED  — đã ngừng dùng, job cũ vẫn tham chiếu snapshot được
 */
public enum VersionStatus {
    DRAFT,
    PUBLISHED,
    ARCHIVED;

    public boolean canTransitionTo(VersionStatus next) {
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
