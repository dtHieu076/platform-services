package com.reportplatform.core.admin.domain.model;

import com.reportplatform.core.admin.domain.event.AdminLoggedInEvent;
import com.reportplatform.core.admin.domain.event.AdminLoginFailedEvent;
import com.reportplatform.core.admin.domain.exception.AdminAccountLockedException;
import com.reportplatform.core.admin.domain.exception.AdminAccountDisabledException;
import com.reportplatform.core.admin.domain.exception.InvalidAdminCredentialsException;
import com.reportplatform.core.shared.domain.AggregateRoot;

import java.util.Objects;

/**
 * Aggregate Root — Admin.
 *
 * <p>Invariant:
 * <ul>
 *   <li>Sai password quá {@code MAX_FAILED_ATTEMPTS} lần liên tiếp → LOCK tài khoản.</li>
 *   <li>Login thành công → reset failedAttempts.</li>
 *   <li>Không thể login khi status != ACTIVE.</li>
 * </ul>
 */
public final class Admin extends AggregateRoot {

    public static final int MAX_FAILED_ATTEMPTS = 5;

    private final AdminId id;
    private final Username username;
    private String displayName;
    private PasswordHash passwordHash;
    private AdminRole role;
    private AdminStatus status;
    private int failedAttempts;

    private Admin(AdminId id, Username username, String displayName, PasswordHash passwordHash,
                  AdminRole role, AdminStatus status, int failedAttempts) {
        this.id = Objects.requireNonNull(id, "id");
        this.username = Objects.requireNonNull(username, "username");
        this.displayName = requireNonBlank(displayName, "displayName");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.status = Objects.requireNonNull(status, "status");
        this.failedAttempts = failedAttempts;
    }

    /** Tạo admin mới. Bắt đầu ACTIVE, failedAttempts = 0. */
    public static Admin create(Username username, String displayName, PasswordHash pwd, AdminRole role) {
        return new Admin(AdminId.newId(), username, displayName, pwd, role, AdminStatus.ACTIVE, 0);
    }

    /** Rebuild từ persistence — KHÔNG emit event. */
    public static Admin reconstitute(AdminId id, Username username, String displayName,
                                     PasswordHash pwd, AdminRole role, AdminStatus status, int failedAttempts) {
        return new Admin(id, username, displayName, pwd, role, status, failedAttempts);
    }

    // ---- Behavior ----------------------------------------------------------

    /**
     * Thử login với password đã hash-match (do infrastructure hash + compare).
     * Domain chỉ nhận boolean matched — không biết BCrypt.
     */
    public void tryLogin(boolean passwordMatched) {
        switch (this.status) {
            case LOCKED    -> throw new AdminAccountLockedException(this.id);
            case DISABLED  -> throw new AdminAccountDisabledException(this.id);
            case ACTIVE    -> { /* fall through */ }
        }
        if (passwordMatched) {
            this.failedAttempts = 0;
            registerEvent(AdminLoggedInEvent.of(this.id, this.username, this.role));
            return;
        }
        this.failedAttempts++;
        registerEvent(AdminLoginFailedEvent.of(this.id, this.username, this.failedAttempts));
        if (this.failedAttempts >= MAX_FAILED_ATTEMPTS) {
            this.status = AdminStatus.LOCKED;
        }
        throw new InvalidAdminCredentialsException();
    }

    public void changePassword(PasswordHash newHash) {
        this.passwordHash = Objects.requireNonNull(newHash, "newHash");
        this.failedAttempts = 0;
    }

    public void rename(String newDisplayName) {
        this.displayName = requireNonBlank(newDisplayName, "displayName");
    }

    public void assignRole(AdminRole newRole) {
        this.role = Objects.requireNonNull(newRole, "role");
    }

    public void disable() { this.status = AdminStatus.DISABLED; }
    public void unlock()  { this.status = AdminStatus.ACTIVE; this.failedAttempts = 0; }

    // ---- Getters -----------------------------------------------------------

    public AdminId id() { return id; }
    public Username username() { return username; }
    public String displayName() { return displayName; }
    public PasswordHash passwordHash() { return passwordHash; }
    public AdminRole role() { return role; }
    public AdminStatus status() { return status; }
    public int failedAttempts() { return failedAttempts; }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
