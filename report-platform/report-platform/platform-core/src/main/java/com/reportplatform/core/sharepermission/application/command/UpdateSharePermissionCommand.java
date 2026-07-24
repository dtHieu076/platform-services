package com.reportplatform.core.sharepermission.application.command;

import com.reportplatform.core.sharepermission.domain.model.PermissionType;

import java.util.UUID;

public record UpdateSharePermissionCommand(UUID permissionId, PermissionType newPermissionType) {}
