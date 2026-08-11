package com.reportplatform.core.job.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature port. Lấy version của 1 definition để tạo job snapshot.
 * Adapter gọi reportdefinition.application.port.out.ReportDefinitionReadModel.
 * Job KHÔNG import reportdefinition.*.
 */
public interface ReportDefinitionLookupPort {

    /** Lấy PUBLISHED version mới nhất (khi Consumer không pin). */
    Optional<PublishedVersion> findPublishedVersion(UUID definitionId);

    /**
     * US-012 S2: lấy version cụ thể theo versionNumber để pin.
     * A1 — chỉ trả version PUBLISHED hoặc ARCHIVED; DRAFT hoặc không tồn tại -> Optional.empty().
     * Use case dịch empty -> VersionNotPinnableException (B1).
     */
    Optional<PublishedVersion> findVersion(UUID definitionId, int versionNumber);

    /**
     * @param ownerTenantId tenant sở hữu definition (để check permission)
     * @param channelDefaultOrdinal 0=SYNC 1=ASYNC 2=AUTO
     * @param complexityRank 0=SIMPLE 1=MEDIUM 2=COMPLEX
     */
    record PublishedVersion(
            UUID definitionId,
            UUID versionId,
            int versionNumber,
            UUID templateId,
            String templateChecksum,
            UUID ownerTenantId,
            int channelDefaultOrdinal,
            int complexityRank
    ) {}
}
