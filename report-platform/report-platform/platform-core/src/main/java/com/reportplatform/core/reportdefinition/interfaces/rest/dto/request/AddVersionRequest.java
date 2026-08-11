package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record AddVersionRequest(
        @NotNull UUID templateId,
        @NotNull ChannelDefault channelDefault,
        @NotNull TemplateComplexity templateComplexity,
        @Valid List<ParameterBindingRequest> bindings,
        UUID providerId,
        @NotEmpty Set<OutputFormat> supportedFormats,
        @NotNull OutputFormat defaultFormat
) {}
