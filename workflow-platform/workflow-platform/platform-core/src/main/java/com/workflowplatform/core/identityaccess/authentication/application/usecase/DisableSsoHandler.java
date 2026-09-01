package com.workflowplatform.core.identityaccess.authentication.application.usecase;

import com.workflowplatform.core.identityaccess.authentication.application.command.DisableSsoCommand;
import com.workflowplatform.core.identityaccess.authentication.application.mapper.SsoConfigurationViewMapper;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.DisableSsoUseCase;
import com.workflowplatform.core.identityaccess.authentication.application.port.out.*;
import com.workflowplatform.core.identityaccess.authentication.application.view.SsoConfigurationView;

public final class DisableSsoHandler implements DisableSsoUseCase {
    private final SsoConfigurationRepositoryPort repo; private final AuthenticationAuditPort audit; private final AuthenticationClockPort clock; private final SsoConfigurationViewMapper mapper;
    public DisableSsoHandler(SsoConfigurationRepositoryPort repo, AuthenticationAuditPort audit, AuthenticationClockPort clock, SsoConfigurationViewMapper mapper) { this.repo=repo; this.audit=audit; this.clock=clock; this.mapper=mapper; }
    public SsoConfigurationView execute(DisableSsoCommand command) { var current=repo.findCurrent().orElseThrow(); var saved=repo.save(current.disable(clock.now())); audit.ssoDisabled(command.actorId(), command.reason()); return mapper.toView(saved); }
}
