package com.reportplatform.core.reportdefinition.application.view;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.OutputFormat;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;
import com.reportplatform.core.reportdefinition.domain.model.VersionStatus;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record VersionView(
        UUID id,
        int versionNumber,
        UUID templateId,
        String templateChecksum,
        VersionStatus status,
        ChannelDefault channelDefault,
        TemplateComplexity templateComplexity,
        List<ParameterBindingView> bindings,
        UUID providerId,
        Set<OutputFormat> supportedFormats,
        OutputFormat defaultFormat,
        Instant createdAt
) {}
