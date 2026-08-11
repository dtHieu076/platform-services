package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateReportDefinitionRequest(
        @NotNull UUID tenantId,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{3,64}$") String reportCode,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 1000) String description,
        @NotNull UUID templateId,
        @NotNull ChannelDefault channelDefault,
        @NotNull TemplateComplexity templateComplexity,
        @Valid List<ParameterBindingRequest> bindings,
        UUID providerId,                                 // nullable — US-011 S4
        @NotEmpty Set<OutputFormat> supportedFormats,    // US-011 S7
        @NotNull OutputFormat defaultFormat              // US-011 S6
) {}
