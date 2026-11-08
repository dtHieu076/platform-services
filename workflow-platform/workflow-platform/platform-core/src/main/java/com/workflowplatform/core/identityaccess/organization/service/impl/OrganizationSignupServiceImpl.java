package com.workflowplatform.core.identityaccess.organization.service.impl;

import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.RegisterUserRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.RegisterUserResponse;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.ResendVerificationRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.VerifyEmailRequest;
import com.workflowplatform.core.identityaccess.organization.dto.SignupDtos.VerifyEmailResponse;
import com.workflowplatform.core.identityaccess.organization.entity.EmailVerificationTokenEntity;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationEmailPort;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort;
import com.workflowplatform.core.identityaccess.organization.integration.OrganizationPorts.OrganizationUserWriterPort.UserSnapshot;
import com.workflowplatform.core.identityaccess.organization.repository.EmailVerificationTokenRepository;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationProvisioningService.ProvisionedOrganization;
import com.workflowplatform.core.identityaccess.organization.service.OrganizationSignupService;
import com.workflowplatform.core.identityaccess.user.policy.UserPasswordPolicy;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import com.workflowplatform.core.shared.port.ClockPort;
import com.workflowplatform.core.shared.port.RateLimitPort;
import com.workflowplatform.core.shared.result.RateLimitDecision;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class OrganizationSignupServiceImpl implements OrganizationSignupService {

    private static final Duration VERIFICATION_TTL = Duration.ofHours(24);
    private static final int RESEND_LIMIT = 3;
    private static final Duration RESEND_WINDOW = Duration.ofHours(1);
    private static final int TOKEN_BYTES = 32;

    private final OrganizationUserWriterPort userWriter;
    private final EmailVerificationTokenRepository tokens;
    private final OrganizationProvisioningService provisioning;
    private final OrganizationEmailPort emailPort;
    private final UserPasswordPolicy passwordPolicy;
    private final RateLimitPort rateLimit;
    private final ClockPort clock;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public RegisterUserResponse register(RegisterUserRequest request) {
        requireRequest(request);
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);

        if (userWriter.existsByEmail(email)) {
            throw BusinessException.of(ErrorCode.EMAIL_ALREADY_EXISTS);
        }
        passwordPolicy.validatePasswordPolicy(request.password());

        Instant now = clock.now();
        String rawToken = newRawToken();
        String tokenHash = sha256(rawToken);

        EmailVerificationTokenEntity token = EmailVerificationTokenEntity.create(
                java.util.UUID.randomUUID(), tokenHash, now.plus(VERIFICATION_TTL), now);
        tokens.save(token);

        java.util.UUID userId;
        try {
            userId = userWriter.createPendingUser(email, request.displayName(), request.password());
        } catch (RuntimeException e) {
            tokens.deleteUnusedByUserId(token.getUserId());
            throw e;
        }

        tokens.deleteUnusedByUserId(token.getUserId());
        EmailVerificationTokenEntity actual = EmailVerificationTokenEntity.create(
                userId, tokenHash, now.plus(VERIFICATION_TTL), now);
        tokens.save(actual);

        emailPort.sendVerificationEmail(email, request.displayName(), rawToken);

        return new RegisterUserResponse(userId, email, true);
    }

    @Override
    public VerifyEmailResponse verifyEmail(VerifyEmailRequest request) {
        if (request == null || request.token() == null || request.token().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_TOKEN_REQUIRED");
        }
        Instant now = clock.now();
        String hash = sha256(request.token().trim());

        EmailVerificationTokenEntity token = tokens
                .findByTokenHash(hash)
                .orElseThrow(
                        () -> BusinessException.of(
                                ErrorCode.VALIDATION_ERROR, "EMAIL_TOKEN_INVALID"));

        token.markUsed(now);
        tokens.save(token);

        userWriter.markEmailVerified(token.getUserId());

        Optional<UserSnapshot> snapshot = findSnapshot(token.getUserId());
        UserSnapshot user = snapshot.orElseThrow(
                () -> BusinessException.of(ErrorCode.USER_NOT_FOUND, "USER_NOT_FOUND"));

        ProvisionedOrganization provisioned = provisioning.provisionPersonalOrganization(
                user.id(), user.email(), user.displayName());

        return new VerifyEmailResponse(
                user.id(), user.email(), provisioned.organizationId(), provisioned.environmentId());
    }

    @Override
    public void resendVerification(ResendVerificationRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_REQUIRED");
        }
        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
        RateLimitDecision decision = rateLimit.evaluate("resend-verification:" + email, RESEND_LIMIT, RESEND_WINDOW);
        if (!decision.allowed()) {
            throw BusinessException.of(
                    ErrorCode.TOO_MANY_REQUESTS, "RESEND_VERIFICATION_RATE_LIMITED");
        }

        Optional<UserSnapshot> snapshot = userWriter.findByEmail(email);
        if (snapshot.isEmpty() || snapshot.get().isVerified()) {
            return;
        }
        UserSnapshot user = snapshot.get();
        if (user.isDisabled())
            return;

        Instant now = clock.now();
        tokens.deleteUnusedByUserId(user.id());
        String rawToken = newRawToken();
        EmailVerificationTokenEntity token = EmailVerificationTokenEntity.create(
                user.id(), sha256(rawToken), now.plus(VERIFICATION_TTL), now);
        tokens.save(token);

        emailPort.sendVerificationEmail(user.email(), user.displayName(), rawToken);
    }

    private Optional<UserSnapshot> findSnapshot(UUID userId) {
        return userWriter.findById(userId);
    }

    private static void requireRequest(RegisterUserRequest request) {
        if (request == null) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "REQUEST_REQUIRED");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_REQUIRED");
        }
        if (request.password() == null || request.password().isBlank()) {
            throw BusinessException.of(ErrorCode.PASSWORD_REQUIRED);
        }
        if (request.displayName() == null || request.displayName().isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "DISPLAY_NAME_REQUIRED");
        }
    }

    private String newRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("TOKEN_HASH_FAILED", e);
        }
    }
}