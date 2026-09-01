package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.UserOwnershipGuardPort;
import java.util.UUID;

public final class JpaUserOwnershipGuardAdapter implements UserOwnershipGuardPort { public boolean ownsActiveProcessDefinition(UUID userId) { return false; } }
