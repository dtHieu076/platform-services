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
 * §8.1 — Cross-feature adapter. Impl {@link ReportDefinitionLookupPort} (job khai báo)
 * bằng cách gọi {@code reportdefinition.application.port.out.ReportDefinitionReadModel}.
 *
 * <p>Job KHÔNG import reportdefinition.* ở domain/application — chỉ adapter (infra) mới được.
 *
 * <p>Chuyển enum reportdefinition → int rank/ordinal cho port (tránh leak enum cross-context).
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
        if (published.isEmpty()) return Optional.empty();
        VersionView v = published.get();

        return Optional.of(new PublishedVersion(
                def.id(),
                v.id(),
                v.versionNumber(),
                v.templateId(),
                v.templateChecksum(),
                def.tenantId(),
                channelOrdinal(v.channelDefault()),
                complexityRank(v.templateComplexity())
        ));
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
