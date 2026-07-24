package com.reportplatform.core.template.application.usecase;

import com.reportplatform.core.template.application.view.TemplateParameterView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.domain.model.ReportTemplate;

final class TemplateViewFactory {
    private TemplateViewFactory() {}

    static TemplateView of(ReportTemplate t) {
        return new TemplateView(
                t.id().value(),
                t.tenantId().value(),
                t.templateCode().value(),
                t.name(),
                t.description(),
                t.outputFormats(),
                t.checksum().value(),
                t.storageKey().value(),
                t.parameters().stream()
                        .map(p -> new TemplateParameterView(p.name(), p.type(), p.description(),
                                p.required(), p.defaultValueExpr()))
                        .toList(),
                null, null
        );
    }
}
