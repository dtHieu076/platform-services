package com.reportplatform.core.reportdefinition.interfaces.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record VersionResponse(
        UUID id, int versionNumber, UUID templateId, String templateChecksum,
        VersionStatus status, ChannelDefault channelDefault, TemplateComplexity templateComplexity,
        List<ParameterBindingResponse> bindings,
        UUID providerId,
        Set<OutputFormat> supportedFormats,
        OutputFormat defaultFormat,
        Instant createdAt
) {}
