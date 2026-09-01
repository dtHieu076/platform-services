package com.workflowplatform.core.identityaccess.bootstrap.application.view;

import java.util.UUID;

public record BootstrapAdministratorView(
        UUID userId,
        String email,
        boolean created,
        boolean platformAdminRoleAdded) {
}
