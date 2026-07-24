package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import com.reportplatform.core.reportdefinition.domain.model.ChannelDefault;
import com.reportplatform.core.reportdefinition.domain.model.TemplateComplexity;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateDraftVersionRequest(
        @NotNull ChannelDefault channelDefault,
        @NotNull TemplateComplexity templateComplexity,
        @Valid List<ParameterBindingRequest> bindings
) {}
