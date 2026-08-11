package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.view.TemplateParameterView;
import com.reportplatform.core.template.application.view.TemplateVersionView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.ReportTemplate;

import java.util.List;

final class TemplateViewFactory {
    private TemplateViewFactory() {}

    static TemplateView of(ReportTemplate t) {
        List<TemplateVersionView> versions = t.versions().stream()
                .map(v -> new TemplateVersionView(
                        v.id().value(),
                        v.versionNumber().value(),
                        v.status(),
                        v.checksum().value(),
                        v.storageKey().value(),
                        v.complexity(),
                        v.subReportCount(),
                        v.parameters().stream()
                                .map(p -> new TemplateParameterView(p.name(), p.type(), p.description(),
                                        p.required(), p.defaultValueExpr()))
                                .toList(),
                        v.createdAt()))
                .toList();
        return new TemplateView(
                t.id().value(), t.tenantId().value(), t.templateCode().value(),
                t.name(), t.description(), t.status(), t.outputFormats(),
                versions, null, null);
    }
}
