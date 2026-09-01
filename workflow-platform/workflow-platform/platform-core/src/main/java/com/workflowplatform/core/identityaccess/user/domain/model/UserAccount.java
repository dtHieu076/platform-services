package com.workflowplatform.core.identityaccess.user.domain.model;

import com.workflowplatform.core.identityaccess.user.domain.valueobject.AccountStatus;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.DisplayName;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.EmailAddress;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.PasswordHash;
import com.workflowplatform.core.identityaccess.user.domain.valueobject.UserId;
import com.workflowplatform.core.shared.application.error.BusinessException;
import com.workflowplatform.core.shared.application.error.ErrorCode;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain Aggregate Root đại diện cho tài khoản người dùng trong hệ thống (Identity Account).
 * Tuân thủ nguyên tắc Bất biến (Immutable Domain Model).
 */
public final class UserAccount {

    private final UserId id;
    private final EmailAddress email;
    private final DisplayName displayName;
    private final PasswordHash passwordHash;
    private final AccountStatus status;
    private final boolean mustChangePassword;
    private final Instant lastLoginAt;
    private final Instant deletedAt;
    private final Instant createdAt;
    private final Instant updatedAt;

    private UserAccount(
            UserId id,
            EmailAddress email,
            DisplayName displayName,
            PasswordHash passwordHash,
            AccountStatus status,
            boolean mustChangePassword,
            Instant lastLoginAt,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.email = Objects.requireNonNull(email, "email");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.passwordHash = passwordHash;
        this.status = Objects.requireNonNull(status, "status");
        this.mustChangePassword = mustChangePassword;
        this.lastLoginAt = lastLoginAt;
        this.deletedAt = deletedAt;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static UserAccount createNew(
            String email,
            String displayName,
            String passwordHash,
            Instant now) {
        return new UserAccount(
                UserId.of(UUID.randomUUID()),
                EmailAddress.of(email),
                DisplayName.of(displayName),
                passwordHash == null ? null : PasswordHash.of(passwordHash),
                AccountStatus.ACTIVE,
                false,
                null,
                null,
                Objects.requireNonNull(now, "now"),
                now);
    }

    public static UserAccount reconstitute(
            UUID id,
            String email,
            String displayName,
            String passwordHash,
            String status,
            boolean mustChangePassword,
            Instant lastLoginAt,
            Instant deletedAt,
            Instant createdAt,
            Instant updatedAt) {
        return new UserAccount(
                UserId.of(id),
                EmailAddress.of(email),
                DisplayName.of(displayName),
                passwordHash == null || passwordHash.isBlank() ? null : PasswordHash.of(passwordHash),
                AccountStatus.fromDbValue(status),
                mustChangePassword,
                lastLoginAt,
                deletedAt,
                createdAt,
                updatedAt);
    }

    public UserAccount updateProfile(String nextDisplayName, Instant now) {
        assertActive();
        return new UserAccount(
                id,
                email,
                DisplayName.of(nextDisplayName),
                passwordHash,
                status,
                mustChangePassword,
                lastLoginAt,
                deletedAt,
                createdAt,
                Objects.requireNonNull(now, "now"));
    }

    public UserAccount disable(Instant now) {
        if (deletedAt != null || status == AccountStatus.DISABLED) {
            return this;
        }
        return new UserAccount(
                id,
                email,
                displayName,
                passwordHash,
                AccountStatus.DISABLED,
                mustChangePassword,
                lastLoginAt,
                Objects.requireNonNull(now, "now"),
                createdAt,
                now);
    }

    public UserAccount changePasswordHash(String newPasswordHash, Instant now) {
        assertActive();
        Objects.requireNonNull(newPasswordHash, "newPasswordHash");
        return new UserAccount(
                id,
                email,
                displayName,
                PasswordHash.of(newPasswordHash),
                status,
                false, // Gỡ bỏ bắt buộc đổi mật khẩu khi tự đổi thành công
                lastLoginAt,
                deletedAt,
                createdAt,
                Objects.requireNonNull(now, "now"));
    }

    public UserAccount forcePasswordReset(
            String temporaryPasswordHash,
            boolean forceChangeOnNextLogin,
            Instant now) {
        assertActive();
        Objects.requireNonNull(temporaryPasswordHash, "temporaryPasswordHash");
        return new UserAccount(
                id,
                email,
                displayName,
                PasswordHash.of(temporaryPasswordHash),
                status,
                forceChangeOnNextLogin,
                lastLoginAt,
                deletedAt,
                createdAt,
                Objects.requireNonNull(now, "now"));
    }

    public UserAccount markLogin(Instant now) {
        assertActive();
        return new UserAccount(
                id,
                email,
                displayName,
                passwordHash,
                status,
                mustChangePassword,
                Objects.requireNonNull(now, "now"),
                deletedAt,
                createdAt,
                now);
    }

    private void assertActive() {
        if (deletedAt != null || status == AccountStatus.DISABLED) {
            throw new BusinessException(
                    ErrorCode.ACCESS_DENIED,
                    "Tài khoản người dùng đã bị vô hiệu hóa hoặc không còn khả dụng trên hệ thống");
        }
    }

    public boolean hasLocalPassword() {
        return passwordHash != null && !passwordHash.value().isBlank();
    }

    public boolean isDisabled() {
        return deletedAt != null || status == AccountStatus.DISABLED;
    }

    public UserId id() {
        return id;
    }

    public EmailAddress email() {
        return email;
    }

    public DisplayName displayName() {
        return displayName;
    }

    public PasswordHash passwordHash() {
        return passwordHash;
    }

    public AccountStatus status() {
        return status;
    }

    public boolean mustChangePassword() {
        return mustChangePassword;
    }

    public Instant lastLoginAt() {
        return lastLoginAt;
    }

    public Instant deletedAt() {
        return deletedAt;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
