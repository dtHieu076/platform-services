package com.reportplatform.core.reportdefinition.application.command;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public record UpdateDraftVersionCommand(
        UUID definitionId,
        UUID versionId,
        ChannelDefault channelDefault,
        TemplateComplexity templateComplexity,
        List<ParameterBindingInput> bindings,
        UUID providerId,
        Set<OutputFormat> supportedFormats,
        OutputFormat defaultFormat
) {}
