package com.reportplatform.core.template.interfaces.rest.dto.request;

import com.reportplatform.core.template.domain.model.TemplateStatus;
import jakarta.validation.constraints.NotNull;

/** US-047: đổi status template. status ∈ {ACTIVE, INACTIVE, ARCHIVED}. */
public record ChangeTemplateStatusRequest(@NotNull TemplateStatus status) {}
