package com.reportplatform.core.sharepermission.infrastructure.ownership;

import com.reportplatform.core.reportdefinition.application.port.out.ReportDefinitionReadModel;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionId;
import com.reportplatform.core.sharepermission.application.port.out.DefinitionOwnershipPort;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature adapter.
 *
 * <p>{@code sharepermission} cần biết ai là owner của definition. Adapter này (thuộc
 * sharepermission.infrastructure) gọi tới {@code reportdefinition.application} — hợp lệ
 * theo ranh giới bounded context.
 *
 * <p>CẤM import: {@code reportdefinition.infrastructure.*} hay {@code reportdefinition.domain.model.*}
 * (ngoài VO ID cần dùng làm parameter — chấp nhận vì id là identity chung).
 */
public final class DefinitionOwnershipAdapter implements DefinitionOwnershipPort {

    private final ReportDefinitionReadModel readModel;

    public DefinitionOwnershipAdapter(ReportDefinitionReadModel readModel) {
        this.readModel = Objects.requireNonNull(readModel);
    }

    @Override
    public Optional<UUID> findOwnerTenantId(UUID definitionId) {
        return readModel.findDetail(ReportDefinitionId.of(definitionId))
                .map(ReportDefinitionView::tenantId);
    }
}
