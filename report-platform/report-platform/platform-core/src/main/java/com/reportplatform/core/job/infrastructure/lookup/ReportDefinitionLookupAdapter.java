package com.reportplatform.core.job.infrastructure.lookup;

import com.reportplatform.core.job.application.port.out.ReportDefinitionLookupPort;
import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 Cross-feature adapter. Impl {@link ReportDefinitionLookupPort} bằng cách gọi
 * reportdefinition.ReportDefinitionReadModel. Job KHÔNG import reportdefinition.* ở
 * domain/application — chỉ adapter (infra) mới được. Chuyển enum -> int rank/ordinal.
 */
public final class ReportDefinitionLookupAdapter implements ReportDefinitionLookupPort {
    private final ReportDefinitionReadModel readModel;

    public ReportDefinitionLookupAdapter(ReportDefinitionReadModel readModel) {
        this.readModel = Objects.requireNonNull(readModel);
    }

    @Override
    public Optional<PublishedVersion> findPublishedVersion(UUID definitionId) {
        Optional<ReportDefinitionView> found = readModel.findDetail(ReportDefinitionId.of(definitionId));
        if (found.isEmpty()) return Optional.empty();
        ReportDefinitionView def = found.get();
        Optional<VersionView> published = def.versions().stream()
                .filter(v -> v.status() == VersionStatus.PUBLISHED)
                .findFirst();
        return published.map(v -> toPublishedVersion(def, v));
    }

    /**
     * US-012 S2 / A1: pin version theo số. Chỉ chấp nhận PUBLISHED hoặc ARCHIVED.
     * DRAFT hoặc không tồn tại -> empty (use case ném VersionNotPinnableException).
     */
    @Override
    public Optional<PublishedVersion> findVersion(UUID definitionId, int versionNumber) {
        Optional<ReportDefinitionView> found = readModel.findDetail(ReportDefinitionId.of(definitionId));
        if (found.isEmpty()) return Optional.empty();
        ReportDefinitionView def = found.get();
        Optional<VersionView> match = def.versions().stream()
                .filter(v -> v.versionNumber() == versionNumber)
                .findFirst();
        if (match.isEmpty()) return Optional.empty();                 // không tồn tại
        VersionView v = match.get();
        if (v.status() == VersionStatus.DRAFT) return Optional.empty(); // A1: DRAFT không pin được
        return Optional.of(toPublishedVersion(def, v));                 // PUBLISHED hoặc ARCHIVED
    }

    private static PublishedVersion toPublishedVersion(ReportDefinitionView def, VersionView v) {
        return new PublishedVersion(
                def.id(),
                v.id(),
                v.versionNumber(),
                v.templateId(),
                v.templateChecksum(),
                def.tenantId(),
                channelOrdinal(v.channelDefault()),
                complexityRank(v.templateComplexity()));
    }

    private static int channelOrdinal(ChannelDefault c) {
        return switch (c) {
            case SYNC -> 0;
            case ASYNC -> 1;
            case AUTO -> 2;
        };
    }
    private static int complexityRank(TemplateComplexity tc) {
        return switch (tc) {
            case SIMPLE -> 0;
            case MEDIUM -> 1;
            case COMPLEX -> 2;
        };
    }
}
