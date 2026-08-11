package com.reportplatform.core.template.application.port.out;

import java.util.UUID;

/**
 * Port out (mirror TenantDependencyContributor): mỗi feature phụ thuộc template
 * (reportdefinition, job) cung cấp 1 implementation để template ĐẾM số tham chiếu
 * mà KHÔNG truy vấn trực tiếp bảng của feature đó.
 *
 * <p>Open/Closed: thêm nguồn phụ thuộc mới = thêm 1 bean contributor, KHÔNG sửa template.
 * Dùng UUID (không phải TemplateId) để adapter feature khác không phải import
 * template.domain.model.
 */
public interface TemplateDependencyContributor {
    /** Loại phụ thuộc: "REPORT_DEFINITION" | "REPORT_JOB" | ... */
    String dependencyType();
    /** Số tham chiếu tới templateId (0 nếu không còn). */
    long countReferences(UUID templateId);
}
