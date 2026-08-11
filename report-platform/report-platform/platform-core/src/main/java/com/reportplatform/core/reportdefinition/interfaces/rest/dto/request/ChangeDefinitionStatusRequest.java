package com.reportplatform.core.reportdefinition.interfaces.rest.dto.request;

import com.reportplatform.core.reportdefinition.domain.model.DefinitionStatus;
import jakarta.validation.constraints.NotNull;

/** US-011 S5: body đổi status Definition. status ∈ {ACTIVE, INACTIVE}. */
public record ChangeDefinitionStatusRequest(@NotNull DefinitionStatus status) {}
