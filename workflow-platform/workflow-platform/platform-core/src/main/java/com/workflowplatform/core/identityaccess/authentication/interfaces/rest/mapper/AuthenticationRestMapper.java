package com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper;

import com.workflowplatform.core.identityaccess.authentication.application.command.LocalLoginCommand;
import com.workflowplatform.core.identityaccess.authentication.application.view.AuthenticationView;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.LocalLoginRequest;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.response.AuthenticationResponse;

public final class AuthenticationRestMapper {
    public LocalLoginCommand toCommand(LocalLoginRequest r, String ip, String userAgent) { return new LocalLoginCommand(r.email(), r.password(), ip, userAgent); }
    public AuthenticationResponse toResponse(AuthenticationView v) { return new AuthenticationResponse(v.token(), v.userId(), v.email(), v.displayName(), v.roles(), v.teamIds(), v.mustChangePassword()); }
}
