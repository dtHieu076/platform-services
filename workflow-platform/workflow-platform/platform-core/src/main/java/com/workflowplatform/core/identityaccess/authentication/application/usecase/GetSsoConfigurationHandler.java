package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.GetSsoConfigurationCommand;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.GetSsoConfigurationUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.SsoConfigurationRepositoryPort;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;

public final class GetSsoConfigurationHandler implements GetSsoConfigurationUseCase { private final SsoConfigurationRepositoryPort repo; public GetSsoConfigurationHandler(SsoConfigurationRepositoryPort repo) { this.repo=repo; } public SsoConfigurationView execute(GetSsoConfigurationCommand command) { return repo.view(); } }
