package com.reportplatform.core.reportdefinition.application.usecase;

import com.reportplatform.core.reportdefinition.application.view.ParameterBindingView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinition;
import com.reportplatform.core.reportdefinition.domain.model.ReportDefinitionVersion;

final class ReportDefinitionViewFactory {
    private ReportDefinitionViewFactory() {}

    static VersionView versionView(ReportDefinitionVersion v) {
        return new VersionView(
                v.id().value(),
                v.versionNumber().value(),
                v.templateId(),
                v.templateChecksum(),
                v.status(),
                v.channelDefault(),
                v.templateComplexity(),
                v.parameterBindings().stream()
                        .map(b -> new ParameterBindingView(b.jrxmlParamName(), b.jsonPath(),
                                b.required(), b.declaredType(), b.deprecatedSinceVersion()))
                        .toList(),
                v.providerId(),
                v.supportedFormats(),
                v.defaultFormat(),
                v.createdAt()
        );
    }

    static ReportDefinitionView definitionView(ReportDefinition d) {
        return new ReportDefinitionView(
                d.id().value(), d.tenantId().value(), d.reportCode().value(),
                d.name(), d.description(), d.status(),
                d.versions().stream().map(ReportDefinitionViewFactory::versionView).toList(),
                null, null
        );
    }
}
