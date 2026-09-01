package com.workflowplatform.core.identityaccess.user.infrastructure.persistence.adapter;

import com.workflowplatform.core.identityaccess.user.application.port.out.PasswordResetTokenPort;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.entity.PasswordResetTokenJpaEntity;
import com.workflowplatform.core.identityaccess.user.infrastructure.persistence.repository.PasswordResetTokenSpringDataRepository;
import java.time.Instant;
import java.util.UUID;

public final class JpaPasswordResetTokenAdapter implements PasswordResetTokenPort { private final PasswordResetTokenSpringDataRepository repo; public JpaPasswordResetTokenAdapter(PasswordResetTokenSpringDataRepository repo) { this.repo=repo; } public void store(UUID userId, String tokenHash, Instant expiresAt) { PasswordResetTokenJpaEntity e=new PasswordResetTokenJpaEntity(); e.setUserId(userId); e.setTokenHash(tokenHash); e.setExpiresAt(expiresAt); repo.save(e); } }
