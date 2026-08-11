package com.reportplatform.core.reportdefinition.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * PA B — port RIÊNG (tách SRP khỏi TemplateSnapshotPort): tra 1 template version theo
 * (templateId, versionNumber) để lấy checksum phục vụ US-044 #3 (impact theo template version).
 *
 * <p>§8.1 — adapter (reportdefinition.infrastructure) gọi template.TemplateReadModel.
 * status để dạng String (TemplateVersionStatus.name()) tránh rò enum template.
 */
public interface TemplateVersionLookupPort {
    Optional<TemplateVersionRef> findVersion(UUID templateId, int versionNumber);
    record TemplateVersionRef(UUID templateId, int versionNumber, String checksum, String status) {}
}
