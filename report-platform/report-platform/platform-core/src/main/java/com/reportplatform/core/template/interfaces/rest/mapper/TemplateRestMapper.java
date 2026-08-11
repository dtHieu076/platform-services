package com.reportplatform.core.template.interfaces.rest.mapper;

import com.reportplatform.core.template.application.command.UpdateTemplateMetadataCommand;
import com.reportplatform.core.template.application.command.UploadTemplateCommand;
import com.reportplatform.core.template.application.view.TemplateSummaryView;
import com.reportplatform.core.template.application.view.TemplateView;
import com.reportplatform.core.template.interfaces.rest.dto.request.UpdateTemplateMetadataRequest;
import com.reportplatform.core.template.interfaces.rest.dto.request.UploadTemplateMetadataRequest;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateParameterResponse;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateResponse;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateSummaryResponse;
import com.reportplatform.core.template.interfaces.rest.dto.response.TemplateVersionResponse;

import java.util.UUID;

public final class TemplateRestMapper {
    private TemplateRestMapper() {}

    public static UploadTemplateCommand toCommand(UploadTemplateMetadataRequest meta,
                                                  byte[] content, boolean force) {
        return new UploadTemplateCommand(
                meta.tenantId(), meta.templateCode(), meta.name(),
                meta.description(), meta.outputFormats(), content, force);
    }

    public static UpdateTemplateMetadataCommand toCommand(UUID id, UpdateTemplateMetadataRequest r) {
        return new UpdateTemplateMetadataCommand(id, r.name(), r.description(), r.outputFormats());
    }

    public static TemplateResponse toResponse(TemplateView v) {
        return new TemplateResponse(
                v.id(), v.tenantId(), v.templateCode(), v.name(), v.description(),
                v.status(), v.outputFormats(),
                v.versions().stream()
                        .map(ver -> new TemplateVersionResponse(
                                ver.versionId(),
                                ver.versionNumber(),
                                ver.status(),
                                ver.checksum(),
                                ver.storageKey(),
                                ver.complexity(),
                                ver.subReportCount(),
                                ver.parameters().stream()
                                        .map(p -> new TemplateParameterResponse(
                                                p.name(), p.type(), p.description(),
                                                p.required(), p.defaultValueExpr()))
                                        .toList(),
                                ver.createdAt()))
                        .toList(),
                v.createdAt(), v.updatedAt());
    }

    public static TemplateSummaryResponse toResponse(TemplateSummaryView v) {
        return new TemplateSummaryResponse(v.id(), v.tenantId(), v.templateCode(), v.name(),
                v.status(), v.outputFormats(), v.createdAt());
    }
}
