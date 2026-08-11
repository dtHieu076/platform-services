package com.reportplatform.core.reportdefinition.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Cross-feature port — reportdefinition đọc snapshot template: checksum + params (type+required)
 * + trạng thái version template + KHẢ NĂNG xuất (outputFormats) để:
 *   - cross-check schema (US-042),
 *   - kiểm template version ACTIVE khi publish Definition (US-010 S7),
 *   - kiểm supportedFormats ⊆ khả năng template (US-011 S8).
 *
 * <p>§8.1 — domain/application KHÔNG import template.*; type/status/format để dạng String
 * (Enum.name()) để không rò enum template.
 */
public interface TemplateSnapshotPort {
    Optional<TemplateSnapshot> lookup(UUID templateId);

    record JrxmlParam(String name, String type, boolean required) {}

    /**
     * @param templateId             id template
     * @param checksum               SHA-256 của JRXML version được chọn
     * @param templateVersionStatus  "PUBLISHED"/"DRAFT"/"ARCHIVED"
     * @param jrxmlParameters        param JRXML kèm type + required
     * @param templateOutputFormats  khả năng xuất của template (US-011 S8), VD ["PDF","XLSX"]
     */
    record TemplateSnapshot(UUID templateId, String checksum, String templateVersionStatus,
                            List<JrxmlParam> jrxmlParameters, List<String> templateOutputFormats) {
        public List<String> parameterNames() {
            return jrxmlParameters.stream().map(JrxmlParam::name).toList();
        }
        public boolean isTemplateVersionActive() {
            return "PUBLISHED".equals(templateVersionStatus);
        }
    }
}
