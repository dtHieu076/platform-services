package com.workflowplatform.core.identityaccess.authentication.service;

import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.CompleteSsoCallbackRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.ConfigureSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.DisableSsoRequest;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoAuthorizeRedirectResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoCallbackResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoConfigurationResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.SsoConnectionTestResponse;
import com.workflowplatform.core.identityaccess.authentication.dto.SsoContracts.TestSsoConnectionRequest;
import com.workflowplatform.core.identityaccess.authentication.entity.SsoConfigurationEntity;
import com.workflowplatform.core.identityaccess.authentication.entity.SsoLoginStateEntity;
import com.workflowplatform.core.identityaccess.authentication.mapper.AuthenticationMapper;
import com.workflowplatform.core.identityaccess.authentication.integration.port.AuthenticationAuditPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.IdentityAccessPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.JwtPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.OrganizationContextPort;
import com.workflowplatform.core.identityaccess.authentication.integration.port.SsoProviderPort;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoConfigurationRepository;
import com.workflowplatform.core.identityaccess.authentication.repository.SsoLoginStateRepository;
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
public class SsoService {

    private static final Duration STATE_TTL = Duration.ofMinutes(10);

    private final SsoConfigurationRepository configRepo;
    private final SsoLoginStateRepository states;
    private final SsoProviderPort ssoProvider;
    private final IdentityAccessPort identity;
    private final OrganizationContextPort orgContext;
    private final OrganizationProvisioningService orgProvisioning;
    private final JwtPort jwt;
    private final AuthenticationAuditPort audit;
    private final ClockPort clock;

    // ============================================================
    // CONFIG
    // ============================================================

    @Transactional(readOnly = true)
    public SsoConfigurationResponse getConfig() {
        return AuthenticationMapper.toConfigResponse(
                configRepo.findFirstByOrderByUpdatedAtDesc().orElse(null));
    }

    public SsoConfigurationResponse configure(ConfigureSsoRequest request) {
        if (!request.testSucceeded()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_TEST_REQUIRED");
        }
        if (!request.confirmed()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_CONFIRMATION_REQUIRED");
        }

        SsoConfigurationEntity config = configRepo
                .findFirstByOrderByUpdatedAtDesc()
                .map(
                        existing -> {
                            existing.update(
                                    request.issuerUrl(),
                                    request.clientId(),
                                    request.clientSecret(),
                                    request.redirectUri(),
                                    request.enabled(),
                                    clock.now());
                            return existing;
                        })
                .orElseGet(
                        () -> SsoConfigurationEntity.create(
                                request.provider(),
                                request.issuerUrl(),
                                request.clientId(),
                                request.clientSecret(),
                                request.redirectUri(),
                                request.enabled(),
                                clock.now()));

        SsoConfigurationEntity saved = configRepo.save(config);
        audit.ssoConfigured(null, saved.getProvider(), saved.getIssuerUrl());

        return AuthenticationMapper.toConfigResponse(saved);
    }

    public SsoConfigurationResponse disable(DisableSsoRequest request) {
        SsoConfigurationEntity current = configRepo
                .findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_NOT_CONFIGURED"));
        current.disable(clock.now());
        SsoConfigurationEntity saved = configRepo.save(current);
        audit.ssoDisabled(null, request.reason());
        return AuthenticationMapper.toConfigResponse(saved);
    }

    @Transactional(readOnly = true)
    public SsoConnectionTestResponse testConnection(TestSsoConnectionRequest request) {
        var view = ssoProvider.testDiscovery(request.issuerUrl());
        audit.ssoConnectionTested(request.issuerUrl(), view.success());
        return AuthenticationMapper.toConnectionTestResponse(
                view.success(), view.message(), view.latencyMs());
    }

    // ============================================================
    // AUTHORIZE / CALLBACK
    // ============================================================

    public SsoAuthorizeRedirectResponse authorize(String redirectUri) {
        SsoConfigurationEntity config = configRepo
                .findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_NOT_CONFIGURED"));

        if (!config.isEnabled()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_DISABLED");
        }

        var pair = ssoProvider.generatePkce();
        String state = UUID.randomUUID().toString();
        var now = clock.now();

        states.save(
                SsoLoginStateEntity.create(
                        state,
                        pair.verifier(),
                        pair.challenge(),
                        redirectUri,
                        now.plus(STATE_TTL),
                        now));

        String url = config.getIssuerUrl()
                + "/authorize?response_type=code"
                + "&client_id="
                + config.getClientId()
                + "&redirect_uri="
                + redirectUri
                + "&state="
                + state
                + "&code_challenge="
                + pair.challenge()
                + "&code_challenge_method=S256";

        return AuthenticationMapper.toAuthorizeResponse(url, state);
    }

    public SsoCallbackResponse completeCallback(CompleteSsoCallbackRequest request) {
        var stateOpt = states.findByState(request.state());
        if (stateOpt.isEmpty()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_STATE_NOT_FOUND");
        }
        var state = stateOpt.orElseThrow();
        if (state.isExpiredAt(clock.now())) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_STATE_EXPIRED");
        }

        SsoConfigurationEntity config = configRepo
                .findFirstByOrderByUpdatedAtDesc()
                .orElseThrow(
                        () -> BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_NOT_CONFIGURED"));

        String idToken = ssoProvider.exchangeCodeForIdToken(
                config.getIssuerUrl(),
                config.getClientId(),
                config.getClientSecret(),
                request.code(),
                request.redirectUri(),
                state.getPkceVerifier());

        var identityView = ssoProvider.verifyIdToken(config.getIssuerUrl(), config.getClientId(), idToken);
        if (identityView.email() == null || identityView.email().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "SSO_EMAIL_REQUIRED");
        }

        UUID userId = ssoProvider.findOrCreateSsoUser(identityView.email(), identityView.displayName());
        UUID organizationId = resolveOrganization(userId, identityView.email(), identityView.displayName());

        var roles = identity.rolesOf(userId);
        var teamIds = identity.teamIdsOf(userId);

        UUID sessionFamilyId = UUID.randomUUID();
        var access = jwt.issueAccess(
                userId, identityView.email(), roles, teamIds, sessionFamilyId, organizationId);

        states.deleteByState(request.state());
        audit.ssoCallbackCompleted(userId, identityView.email());

        return AuthenticationMapper.toCallbackResponse(
                access.token(), request.redirectUri(), userId, identityView.email());
    }

    private UUID resolveOrganization(UUID userId, String email, String displayName) {
        UUID preferred = identity.findById(userId).map(a -> a.defaultOrganizationId()).orElse(null);
        if (preferred != null && orgContext.isActiveMember(userId, preferred)) {
            return preferred;
        }

        var existing = orgContext.findFirstActiveOrganizationId(userId);
        if (existing.isPresent()) {
            return existing.get();
        }

        ProvisionedOrganization provisioned = orgProvisioning.provisionPersonalOrganization(userId, email, displayName);
        return provisioned.organizationId();
    }
}