package com.reportplatform.core.reportdefinition.domain.model;

/**
 * Trạng thái BẬT/TẮT của cả Report Definition (US-011 S5). Khác {@link VersionStatus}
 * (vòng đời từng version). INACTIVE => Consumer gọi báo cáo nhận 404 (enforce ở EP-003/US-041).
 * Transition: ACTIVE ↔ INACTIVE (không có terminal state).
 */
public enum DefinitionStatus {
    ACTIVE, INACTIVE
}
