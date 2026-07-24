package com.reportplatform.core.sharepermission.interfaces.rest.dto.request;

import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import jakarta.validation.constraints.NotNull;

public record UpdateSharePermissionRequest(@NotNull PermissionType newPermissionType) {}
