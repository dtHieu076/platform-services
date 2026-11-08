package com.workflowplatform.core.identityaccess.user.entity;

import com.workflowplatform.core.shared.error.BusinessException;
import com.workflowplatform.core.shared.error.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Aggregate Root cho tài khoản người dùng.
 *
 * <p>Business method tự throw {@link BusinessException} khi vi phạm invariant — Service KHÔNG
 * validate lại state trước khi gọi.
 */
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UserEntity {

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_DISABLED = "disabled";
    public static final String STATUS_PENDING_VERIFICATION = "pending_verification";
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int EMAIL_MAX = 254;
    private static final int DISPLAY_NAME_MIN = 2;
    private static final int DISPLAY_NAME_MAX = 120;

    @Id
    private UUID id;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "status", nullable = false, length = 50)
    private String status;

    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "default_organization_id")
    private UUID defaultOrganizationId;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // ============================================================
    // FACTORY
    // ============================================================

    public static UserEntity createNew(String email, String displayName, String passwordHash) {
        UserEntity entity = new UserEntity();
        entity.setId(UUID.randomUUID());
        entity.setEmail(validateEmail(email));
        entity.setDisplayName(validateDisplayName(displayName));
        entity.setPasswordHash(requireNonBlank(passwordHash, "passwordHash"));
        entity.setStatus(STATUS_ACTIVE);
        entity.setMustChangePassword(false);
        return entity;
    }

    public static UserEntity createSsoUser(String email, String displayName) {
        UserEntity entity = new UserEntity();
        entity.setId(UUID.randomUUID());
        entity.setEmail(validateEmail(email));
        entity.setDisplayName(validateDisplayName(displayName));
        // SSO user không có mật khẩu, gán một placeholder không hợp lệ để pass NOT NULL
        entity.setPasswordHash("!SSO_USER_NO_PASSWORD!");
        entity.setStatus(STATUS_ACTIVE);
        entity.setMustChangePassword(false);
        // SSO đã verify email
        return entity;
    }

    // ============================================================
    // BUSINESS METHODS
    // ============================================================

    public static UserEntity createPending(String email, String displayName, String passwordHash) {
        UserEntity entity = createNew(email, displayName, passwordHash);
        entity.setStatus(STATUS_PENDING_VERIFICATION);
        entity.setMustChangePassword(false);
        return entity;
    }

    public void verifyEmail(Instant now) {
        if (this.emailVerifiedAt != null)
            return;
        this.emailVerifiedAt = Objects.requireNonNull(now, "now");
        if (STATUS_PENDING_VERIFICATION.equalsIgnoreCase(this.status)) {
            this.status = STATUS_ACTIVE;
        }
    }

    public boolean hasVerifiedEmail() {
        return this.emailVerifiedAt != null;
    }

    public void updateProfile(String nextDisplayName) {
        assertActive();
        this.displayName = validateDisplayName(nextDisplayName);
    }

    /** Vô hiệu hoá tài khoản — idempotent (gọi 2 lần không throw). */
    public void disable(Instant now) {
        if (isDisabled()) {
            return;
        }
        Objects.requireNonNull(now, "now");
        this.status = STATUS_DISABLED;
        this.deletedAt = now;
    }

    /** Tự đổi mật khẩu — gỡ cờ mustChangePassword. */
    public void changePasswordHash(String newHash) {
        assertActive();
        this.passwordHash = requireNonBlank(newHash, "passwordHash");
        this.mustChangePassword = false;
    }

    /** Admin reset — giữ cờ mustChange theo yêu cầu admin. */
    public void forcePasswordReset(String tempHash, boolean forceChangeOnNextLogin) {
        assertActive();
        this.passwordHash = requireNonBlank(tempHash, "passwordHash");
        this.mustChangePassword = forceChangeOnNextLogin;
    }

    public void markLogin(Instant now) {
        assertActive();
        this.lastLoginAt = Objects.requireNonNull(now, "now");
    }

    // ============================================================
    // QUERY HELPERS
    // ============================================================

    public boolean isDisabled() {
        return deletedAt != null || STATUS_DISABLED.equalsIgnoreCase(status);
    }

    public boolean hasLocalPassword() {
        return passwordHash != null && !passwordHash.isBlank();
    }

    // ============================================================
    // INTERNAL VALIDATION
    // ============================================================

    private void assertActive() {
        if (isDisabled()) {
            throw BusinessException.of(
                    ErrorCode.ACCESS_DENIED,
                    "Tài khoản người dùng đã bị vô hiệu hóa hoặc không còn khả dụng trên hệ thống");
        }
    }

    private static String validateEmail(String value) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "EMAIL_REQUIRED");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > EMAIL_MAX || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "INVALID_EMAIL_FORMAT");
        }
        return normalized;
    }

    private static String validateDisplayName(String value) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, "DISPLAY_NAME_REQUIRED");
        }
        String normalized = value.trim();
        if (normalized.length() < DISPLAY_NAME_MIN || normalized.length() > DISPLAY_NAME_MAX) {
            throw BusinessException.of(
                    ErrorCode.VALIDATION_ERROR,
                    "Tên hiển thị phải từ " + DISPLAY_NAME_MIN + " đến " + DISPLAY_NAME_MAX + " ký tự");
        }
        return normalized;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw BusinessException.of(ErrorCode.VALIDATION_ERROR, field + "_REQUIRED");
        }
        return value;
    }
}
