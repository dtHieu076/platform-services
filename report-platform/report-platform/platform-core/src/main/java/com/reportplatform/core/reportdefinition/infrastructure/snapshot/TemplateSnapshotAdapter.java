package com.reportplatform.core.reportdefinition.infrastructure.snapshot;

import com.reportplatform.core.reportdefinition.application.port.out.TemplateSnapshotPort;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.view.TemplateVersionView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 cross-feature adapter. Snapshot template: checksum + params(type+required) +
 * trạng thái version + khả năng xuất (outputFormats -> List<String> qua .name()).
 * Chọn version PUBLISHED (fallback mới nhất). Không rò enum template.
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

        Optional<TemplateVersionView> version = v.versions().stream()
                .filter(x -> "PUBLISHED".equals(x.status().name()))
                .findFirst()
                .or(() -> v.versions().stream()
                        .max(Comparator.comparingInt(TemplateVersionView::versionNumber)));
        if (version.isEmpty()) return Optional.empty();

        TemplateVersionView ver = version.get();
        String status = ver.status().name();
        List<JrxmlParam> params = ver.parameters().stream()
                .map(p -> new JrxmlParam(p.name(), p.type().name(), p.required()))
                .toList();
        // Khả năng xuất của template ở cấp template (US-011 S8).
        List<String> outputFormats = v.outputFormats().stream().map(Enum::name).toList();
        return Optional.of(new TemplateSnapshot(v.id(), ver.checksum(), status, params, outputFormats));
    }
}
