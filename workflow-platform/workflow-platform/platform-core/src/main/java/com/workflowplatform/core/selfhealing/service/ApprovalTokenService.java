package com.workflowplatform.core.selfhealing.service;

import com.workflowplatform.core.selfhealing.domain.incident.entity.ApprovalTokenEntity;
import com.workflowplatform.core.selfhealing.repository.ApprovalTokenRepository;
import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApprovalTokenService {

  private final ApprovalTokenRepository repo;
  private final int tokenTtlMinutes;
  private final SecureRandom random = new SecureRandom();

  public ApprovalTokenService(
      ApprovalTokenRepository repo,
      @Value("${platform.selfhealing.approval.token-ttl-minutes:10080}") int tokenTtlMinutes) {
    this.repo = repo;
    this.tokenTtlMinutes = tokenTtlMinutes;
  }

  @Transactional
  public IssuedToken issue(UUID remediationRunId, UUID failureId, Instant now) {
    byte[] raw = new byte[32];
    random.nextBytes(raw);
    String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    String hash = sha256(rawToken);

    Instant expires = now.plusSeconds(tokenTtlMinutes * 60L);
    repo.save(ApprovalTokenEntity.create(hash, failureId, remediationRunId, expires, now));
    return new IssuedToken(rawToken, expires);
  }

  @Transactional
  public ApprovalTokenEntity verifyAndConsume(String rawToken, UUID actorId, Instant now) {
    if (rawToken == null || rawToken.isBlank()) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_APPROVAL_TOKEN_INVALID, "Approval token required");
    }
    String hash = sha256(rawToken);
    ApprovalTokenEntity entity =
        repo.findByTokenHash(hash)
            .orElseThrow(
                () ->
                    BusinessException.of(
                        ErrorCode.SELF_HEALING_APPROVAL_TOKEN_INVALID, "Token not found"));
    if (entity.getUsedAt() != null) {
      throw BusinessException.of(
          ErrorCode.SELF_HEALING_APPROVAL_TOKEN_INVALID, "Token already used");
    }
    if (!entity.getExpiresAt().isAfter(now)) {
      throw BusinessException.of(ErrorCode.SELF_HEALING_APPROVAL_TOKEN_EXPIRED, "Token expired");
    }
    entity.markUsed(actorId, now);
    return repo.save(entity);
  }

  public Optional<ApprovalTokenEntity> peek(String rawToken) {
    if (rawToken == null || rawToken.isBlank()) return Optional.empty();
    return repo.findByTokenHash(sha256(rawToken));
  }

  private static String sha256(String input) {
    try {
      byte[] d =
          MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(d);
    } catch (Exception e) {
      throw new IllegalStateException("APPROVAL_TOKEN_HASH_FAILED", e);
    }
  }

  public record IssuedToken(String rawToken, Instant expiresAt) {}
}
