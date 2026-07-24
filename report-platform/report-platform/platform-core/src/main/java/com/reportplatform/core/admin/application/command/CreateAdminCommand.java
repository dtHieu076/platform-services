package com.reportplatform.core.admin.application.command;

import com.reportplatform.core.admin.domain.model.AdminRole;

public record CreateAdminCommand(
        String username,
        String displayName,
        String rawPassword,
        AdminRole role
) {}
