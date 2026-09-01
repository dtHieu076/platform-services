package com.workflowplatform.core.identityaccess.authentication.infrastructure.transaction;

import com.workflowplatform.core.identityaccess.authentication.application.port.in.ConfigureSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.command.ConfigureSsoCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;
import org.springframework.transaction.annotation.Transactional;

public final class TransactionalConfigureSsoUseCase implements ConfigureSsoUseCase { private final ConfigureSsoUseCase delegate; public TransactionalConfigureSsoUseCase(ConfigureSsoUseCase delegate) { this.delegate=delegate; } @Transactional public SsoConfigurationView execute(ConfigureSsoCommand command) { return delegate.execute(command); } }
