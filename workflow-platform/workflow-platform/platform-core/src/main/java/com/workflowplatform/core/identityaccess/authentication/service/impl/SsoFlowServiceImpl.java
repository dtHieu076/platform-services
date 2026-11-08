package com.workflowplatform.core.identityaccess.authentication.service.impl;

import com.workflowplatform.core.identityaccess.authentication.dto.request.CompleteSsoCallbackRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoAuthorizeRedirectResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.response.SsoCallbackResponse;
import com.workflowplatform.core.identityaccess.authentication.entity.SsoLoginStateEntity;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAccountPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationAuthorizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.AuthenticationOrganizationPort;
import com.workflowplatform.core.identityaccess.authentication.integration.JwtIssuerPort;
import com.workflowplatform.core.identityaccess.authentication.integration.PkceGeneratorPort;
import com.workflowplatform.core.identityaccess.authentication.integration.SsoIdTokenVerifierPort;
import com.workflowplatform.core.identityaccess.authentication.integration.SsoTokenExchangePort;
import com.workflowplatform.core.identityaccess.authentication.integration.SsoUserProvisioningPort;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.policy.SsoAuthorizePolicy;
import com.workflowplatform.core.identityaccess.authentication.policy.SsoCallbackPolicy;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoConfigurationRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoLoginStateRepository;
import com.workflowplatform.core.identityaccess.authentication.service.SsoFlowService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService.ProvisionedOrganization;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class SsoFlowServiceImpl implements SsoFlowService {

    private final SsoConfigurationRepository configRepo;
    private final SsoLoginStateRepository states;
    private final PkceGeneratorPort pkce;
    private final SsoTokenExchangePort exchange;
    private final SsoIdTokenVerifierPort verifier;
    private final SsoUserProvisioningPort provisioning;
    private final AuthenticationAccountPort accounts;
    private final AuthenticationAuthorizationPort authorization;
    private final AuthenticationOrganizationPort organizations;
    private final OrganizationProvisioningService orgProvisioning;
    private final JwtIssuerPort jwtIssuer;
    private final AuthenticationAuditPort audit;
    private final SsoAuthorizePolicy authorizePolicy;
    private final SsoCallbackPolicy callbackPolicy;
    private final ClockPort clock;

    @Override
    public SsoAuthorizeRedirectResponse startAuthorize(String redirectUri) {
        var config = configRepo
                .findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_NOT_CONFIGURED"));
        authorizePolicy.validateEnabled(config.isEnabled());

        var pair = pkce.generate();
        String state = UUID.randomUUID().toString();

        states.save(
                SsoLoginStateEntity.create(
                        state,
                        pair.verifier(),
                        pair.challenge(),
                        redirectUri,
                        clock.now().plus(Duration.ofMinutes(10)),
                        clock.now()));

        String url = config.getIssuerUrl()
                + "/authorize?response_type=code"
                + "&client_id=" + config.getClientId()
                + "&redirect_uri=" + redirectUri
                + "&state=" + state
                + "&code_challenge=" + pair.challenge()
                + "&code_challenge_method=S256";

        return AuthenticationMapper.toAuthorizeResponse(url, state);
    }

    @Override
    public SsoCallbackResponse completeCallback(CompleteSsoCallbackRequest request) {
        var stateOpt = states.findByState(request.state());
        callbackPolicy.validateState(
                stateOpt.isPresent(),
                stateOpt.map(s -> s.isExpiredAt(clock.now())).orElse(true));

        var state = stateOpt.orElseThrow();
        var config = configRepo
                .findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_NOT_CONFIGURED"));

        String idToken = exchange.exchangeCodeForIdToken(
                config.getIssuerUrl(),
                config.getClientId(),
                config.getClientSecret(),
                request.code(),
                request.redirectUri(),
                state.getPkceVerifier());

        var identity = verifier.verify(config.getIssuerUrl(), config.getClientId(), idToken);
        if (identity.email() == null || identity.email().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_EMAIL_REQUIRED");
        }

        UUID userId = provisioning.findOrCreateSsoUser(identity.email(), identity.displayName());
        UUID organizationId = resolveOrganization(userId, identity.email(), identity.displayName());

        var roles = authorization.rolesOf(userId);
        var teamIds = authorization.teamIdsOf(userId);

        UUID sessionFamilyId = UUID.randomUUID();
        var access = jwtIssuer.issueAccess(
                userId, identity.email(), roles, teamIds, sessionFamilyId, organizationId);

        states.deleteByState(request.state());
        audit.ssoCallbackCompleted(userId, identity.email());

        return AuthenticationMapper.toCallbackResponse(
                access.token(), request.redirectUri(), userId, identity.email());
    }

    private UUID resolveOrganization(UUID userId, String email, String displayName) {
        UUID preferred = accounts.findById(userId).map(a -> a.defaultOrganizationId()).orElse(null);
        if (preferred != null && organizations.isActiveMember(userId, preferred)) {
            return preferred;
        }

        var existing = organizations.findFirstActiveOrganizationId(userId);
        if (existing.isPresent()) {
            return existing.get();
        }

        ProvisionedOrganization provisioned = orgProvisioning.provisionPersonalOrganization(userId, email, displayName);
        return provisioned.organizationId();
    }
}