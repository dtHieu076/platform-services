package com.reportplatform.core.reportdefinition.infrastructure.snapshot;

import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.view.TemplateParameterView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 — Cross-feature adapter.
 *
 * <p>Reportdefinition (feature X) cần đọc data từ template (feature Y).
 * X tự khai báo port {@link TemplateSnapshotPort}. Adapter ở đây (thuộc X.infrastructure)
 * mới được phép import {@code template.application.*} — đó là READ side public
 * của feature template.
 *
 * <p>KHÔNG được import {@code template.domain.model.*} hay {@code template.infrastructure.*}.
 */
public final class TemplateSnapshotAdapter implements TemplateSnapshotPort {

    private final TemplateReadModel templateReadModel;

    public TemplateSnapshotAdapter(TemplateReadModel templateReadModel) {
        this.templateReadModel = Objects.requireNonNull(templateReadModel);
    }

    @Override
    public Optional<TemplateSnapshot> lookup(UUID templateId) {
        Optional<TemplateView> found = templateReadModel.findDetail(TemplateId.of(templateId));
        if (found.isEmpty()) return Optional.empty();
        TemplateView v = found.get();
        List<String> paramNames = v.parameters().stream()
                .map(TemplateParameterView::name)
                .toList();
        return Optional.of(new TemplateSnapshot(v.id(), v.checksum(), paramNames));
    }
}
