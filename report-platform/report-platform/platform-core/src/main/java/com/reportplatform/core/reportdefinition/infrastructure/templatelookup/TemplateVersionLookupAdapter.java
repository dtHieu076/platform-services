package com.reportplatform.core.reportdefinition.infrastructure.templatelookup;

import com.reportplatform.core.reportdefinition.application.port.out.TemplateVersionLookupPort;
import com.reportplatform.core.template.application.port.out.TemplateReadModel;
import com.reportplatform.core.template.application.view.TemplateVersionView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.TemplateId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * §8.1 cross-feature adapter. Tra template version theo số để lấy checksum (US-044 #3).
 * Không import template.domain.model ngoài TemplateId; status/checksum lấy qua view.
 */
public final class TemplateVersionLookupAdapter implements TemplateVersionLookupPort {
    private final TemplateReadModel templateReadModel;

    public TemplateVersionLookupAdapter(TemplateReadModel templateReadModel) {
        this.templateReadModel = Objects.requireNonNull(templateReadModel);
    }

    @Override
    public Optional<TemplateVersionRef> findVersion(UUID templateId, int versionNumber) {
        Optional<TemplateView> found = templateReadModel.findDetail(TemplateId.of(templateId));
        if (found.isEmpty()) return Optional.empty();
        return found.get().versions().stream()
                .filter(v -> v.versionNumber() == versionNumber)
                .findFirst()
                .map(v -> new TemplateVersionRef(
                        templateId, v.versionNumber(), v.checksum(), v.status().name()));
    }
}
