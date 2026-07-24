package com.reportplatform.core.reportdefinition.domain.service;

import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersion;

import java.util.List;
import java.util.Objects;

/**
 * Domain Service — chính sách quyết định KHI NÀO cần bump version mới thay vì sửa DRAFT.
 *
 * <p>§14 — thuần policy: nhận VO/primitive qua method, KHÔNG có field kiểu Port,
 * KHÔNG gọi port ngoài. Stateless.
 *
 * <p>Rule:
 * <ul>
 *   <li>Khi client "update" definition:
 *     <ul>
 *       <li>Nếu chưa có PUBLISHED và có DRAFT → sửa trực tiếp DRAFT.</li>
 *       <li>Nếu đã có PUBLISHED → BẮT BUỘC tạo version mới (không sửa PUBLISHED).</li>
 *     </ul>
 *   </li>
 *   <li>Khi update templateId (đổi template) → luôn tạo version mới (breaking change).</li>
 * </ul>
 */
public final class VersioningPolicy {

    public VersioningPolicy() {}

    /**
     * Quyết định có nên tạo version mới không, khi client gọi "update bindings/mode/complexity".
     *
     * @return true nếu cần tạo version mới; false nếu có thể sửa DRAFT hiện tại.
     */
    public boolean shouldBumpVersion(ReportDefinition def, boolean templateChanged) {
        Objects.requireNonNull(def, "def");
        if (templateChanged) return true;
        List<ReportDefinitionVersion> versions = def.versions();
        boolean hasPublished = versions.stream().anyMatch(v -> v.status().isUsableForNewJobs());
        boolean hasDraft = def.findLatestDraft().isPresent();
        // Có PUBLISHED và không có DRAFT → phải bump
        // Có PUBLISHED và có DRAFT → sửa DRAFT (không bump)
        // Không PUBLISHED (chỉ DRAFT hoặc ARCHIVED) → sửa DRAFT (không bump)
        if (hasPublished && !hasDraft) return true;
        return false;
    }
}
