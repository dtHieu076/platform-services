package com.reportplatform.core.reportdefinition.application.command;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;

import java.util.List;
import java.util.UUID;

/**
 * Update DRAFT version. Nếu VersioningPolicy quyết định phải bump → controller phải
 * gọi AddVersion thay vì UpdateDraftVersion. Ở đây use case throw VersionNotMutable
 * nếu status != DRAFT.
 */
public record UpdateDraftVersionCommand(
        UUID definitionId,
        UUID versionId,
        ChannelDefault channelDefault,
        TemplateComplexity templateComplexity,
        List<ParameterBindingInput> bindings
) {}
