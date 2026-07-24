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

import java.util.UUID;

public final class TemplateRestMapper {
    private TemplateRestMapper() {}

    public static UploadTemplateCommand toCommand(UploadTemplateMetadataRequest meta, byte[] content) {
        return new UploadTemplateCommand(
                meta.tenantId(), meta.templateCode(), meta.name(),
                meta.description(), meta.outputFormats(), content
        );
    }

    public static UpdateTemplateMetadataCommand toCommand(UUID id, UpdateTemplateMetadataRequest r) {
        return new UpdateTemplateMetadataCommand(id, r.name(), r.description(), r.outputFormats());
    }

    public static TemplateResponse toResponse(TemplateView v) {
        return new TemplateResponse(
                v.id(), v.tenantId(), v.templateCode(), v.name(), v.description(),
                v.outputFormats(), v.checksum(), v.storageKey(),
                v.parameters().stream()
                        .map(p -> new TemplateParameterResponse(p.name(), p.type(), p.description(),
                                p.required(), p.defaultValueExpr()))
                        .toList(),
                v.createdAt(), v.updatedAt()
        );
    }

    public static TemplateSummaryResponse toResponse(TemplateSummaryView v) {
        return new TemplateSummaryResponse(v.id(), v.tenantId(), v.templateCode(), v.name(),
                v.outputFormats(), v.createdAt());
    }
}
