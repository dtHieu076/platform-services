package com.reportplatform.core.admin.application.command;

import com.reportplatform.core.admin.domain.model.AdminStatus;

import java.util.UUID;

public record UpdateAdminStatusCommand(UUID adminId, AdminStatus newStatus) {}
