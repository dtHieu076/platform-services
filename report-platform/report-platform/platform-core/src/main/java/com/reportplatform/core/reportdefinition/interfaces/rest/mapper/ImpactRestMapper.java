package com.reportplatform.core.reportdefinition.interfaces.rest.mapper;

import com.reportplatform.core.reportdefinition.application.view.DefinitionVersionImpactView;
import com.reportplatform.core.reportdefinition.application.view.FieldImpactView;
import com.reportplatform.core.reportdefinition.application.view.TemplateVersionImpactView;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.DefinitionVersionImpactResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.FieldImpactResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.TemplateVersionImpactResponse;

public final class ImpactRestMapper {
    private ImpactRestMapper() {}

    public static DefinitionVersionImpactResponse toResponse(DefinitionVersionImpactView v) {
        return new DefinitionVersionImpactResponse(
                v.definitionId(), v.versionId(), v.jobDataAvailable(),
                v.totalJobs(), v.distinctConsumers(), v.pinnedConsumers(), v.runningJobs(),
                v.lastSubmittedAt(), v.verdict(), v.message());
    }

    public static TemplateVersionImpactResponse toResponse(TemplateVersionImpactView v) {
        return new TemplateVersionImpactResponse(
                v.templateId(), v.versionNumber(), v.templateVersionExists(), v.checksum(),
                v.definitionsReferencing(), v.jobDataAvailable(),
                v.totalJobs(), v.runningJobs(), v.lastSubmittedAt(), v.verdict(), v.message());
    }

    public static FieldImpactResponse toResponse(FieldImpactView v) {
        return new FieldImpactResponse(
                v.definitionId(), v.versionId(), v.fieldName(),
                v.fieldExists(), v.deprecatedSinceVersion(),
                v.fieldUsageTraceable(),
                v.fieldUsedJobs(), v.fieldDeclaredJobs(), v.fieldLastUsedAt(),
                v.verdict(), v.message());
    }
}
