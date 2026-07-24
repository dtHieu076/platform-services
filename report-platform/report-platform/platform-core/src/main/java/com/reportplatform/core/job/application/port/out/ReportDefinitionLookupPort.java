package com.reportplatform.core.job.application.port.out;

import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature port. Lấy PUBLISHED version của 1 definition để tạo job snapshot.
 * Adapter (lượt 9) gọi reportdefinition.application.port.out.ReportDefinitionReadModel.
 * Job KHÔNG import reportdefinition.*.
 */
public interface ReportDefinitionLookupPort {

    Optional<PublishedVersion> findPublishedVersion(UUID definitionId);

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
