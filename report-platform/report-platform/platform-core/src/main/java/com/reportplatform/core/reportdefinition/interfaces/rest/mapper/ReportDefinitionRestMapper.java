package com.reportplatform.core.reportdefinition.interfaces.rest.mapper;

import com.reportplatform.core.reportdefinition.application.command.AddVersionCommand;
import com.reportplatform.core.reportdefinition.application.command.CreateReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.command.ParameterBindingInput;
import com.reportplatform.core.reportdefinition.application.command.RenameReportDefinitionCommand;
import com.reportplatform.core.reportdefinition.application.command.UpdateDraftVersionCommand;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionSummaryView;
import com.reportplatform.core.reportdefinition.application.view.ReportDefinitionView;
import com.reportplatform.core.reportdefinition.application.view.VersionView;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.AddVersionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.CreateReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.ParameterBindingRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.RenameReportDefinitionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.request.UpdateDraftVersionRequest;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ParameterBindingResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ReportDefinitionResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.ReportDefinitionSummaryResponse;
import com.reportplatform.core.reportdefinition.interfaces.rest.dto.response.VersionResponse;

import java.util.List;
import java.util.UUID;

public final class ReportDefinitionRestMapper {
    private ReportDefinitionRestMapper() {}

    private static List<ParameterBindingInput> toInputs(List<ParameterBindingRequest> reqs) {
        return reqs == null ? List.of() : reqs.stream()
                .map(r -> new ParameterBindingInput(r.jrxmlParamName(), r.jsonPath(), r.required(),
                        r.declaredType()))
                .toList();
    }

    public static CreateReportDefinitionCommand toCommand(CreateReportDefinitionRequest r) {
        return new CreateReportDefinitionCommand(
                r.tenantId(), r.reportCode(), r.name(), r.description(),
                r.templateId(), r.channelDefault(), r.templateComplexity(),
                toInputs(r.bindings()),
                r.providerId(), r.supportedFormats(), r.defaultFormat()
        );
    }

    public static AddVersionCommand toCommand(UUID definitionId, AddVersionRequest r) {
        return new AddVersionCommand(
                definitionId, r.templateId(), r.channelDefault(), r.templateComplexity(),
                toInputs(r.bindings()),
                r.providerId(), r.supportedFormats(), r.defaultFormat()
        );
    }

    public static UpdateDraftVersionCommand toCommand(UUID defId, UUID versionId,
                                                       UpdateDraftVersionRequest r) {
        return new UpdateDraftVersionCommand(
                defId, versionId, r.channelDefault(), r.templateComplexity(),
                toInputs(r.bindings()),
                r.providerId(), r.supportedFormats(), r.defaultFormat()
        );
    }

    public static RenameReportDefinitionCommand toCommand(UUID id, RenameReportDefinitionRequest r) {
        return new RenameReportDefinitionCommand(id, r.name(), r.description());
    }

    public static VersionResponse toResponse(VersionView v) {
        return new VersionResponse(
                v.id(), v.versionNumber(), v.templateId(), v.templateChecksum(),
                v.status(), v.channelDefault(), v.templateComplexity(),
                v.bindings().stream()
                        .map(b -> new ParameterBindingResponse(b.jrxmlParamName(), b.jsonPath(),
                                b.required(), b.declaredType(), b.deprecatedSinceVersion()))
                        .toList(),
                v.providerId(), v.supportedFormats(), v.defaultFormat(),
                v.createdAt()
        );
    }

    public static ReportDefinitionResponse toResponse(ReportDefinitionView v) {
        return new ReportDefinitionResponse(
                v.id(), v.tenantId(), v.reportCode(), v.name(), v.description(),
                v.status(),
                v.versions().stream().map(ReportDefinitionRestMapper::toResponse).toList(),
                v.createdAt(), v.updatedAt()
        );
    }

    public static ReportDefinitionSummaryResponse toResponse(ReportDefinitionSummaryView v) {
        return new ReportDefinitionSummaryResponse(
                v.id(), v.tenantId(), v.reportCode(), v.name(),
                v.status(),
                v.totalVersions(), v.publishedVersionNumber(), v.createdAt()
        );
    }
}
