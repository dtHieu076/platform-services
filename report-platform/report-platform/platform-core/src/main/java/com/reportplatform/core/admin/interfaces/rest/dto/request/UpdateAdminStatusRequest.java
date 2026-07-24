package com.reportplatform.core.admin.interfaces.rest.dto.request;

import com.reportplatform.core.admin.domain.model.AdminStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateAdminStatusRequest(@NotNull AdminStatus newStatus) {}
