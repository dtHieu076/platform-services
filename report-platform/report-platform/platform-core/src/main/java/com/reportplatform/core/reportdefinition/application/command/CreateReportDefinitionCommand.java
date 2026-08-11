package com.reportplatform.core.reportdefinition.application.command;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateReportDefinitionCommand(
        UUID tenantId,
        String reportCode,
        String name,
        String description,
        UUID templateId,
        ChannelDefault channelDefault,
        TemplateComplexity templateComplexity,
        List<ParameterBindingInput> bindings,
        UUID providerId,                        // nullable (S4)
        Set<OutputFormat> supportedFormats,     // S7
        OutputFormat defaultFormat              // S6
) {}
