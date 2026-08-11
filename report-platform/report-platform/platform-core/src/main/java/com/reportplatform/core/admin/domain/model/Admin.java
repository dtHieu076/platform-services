package com.reportplatform.core.admin.domain.model;

import com.reportplatform.core.admin.domain.event.AdminCreatedEvent;
import com.reportplatform.core.admin.domain.event.AdminLockedEvent;
import com.reportplatform.core.admin.domain.event.AdminLoggedInEvent;
import com.reportplatform.core.admin.domain.event.AdminLoginFailedEvent;
import com.reportplatform.core.admin.domain.event.AdminPasswordChangedEvent;
import com.reportplatform.core.admin.domain.event.AdminStatusChangedEvent;
import com.reportplatform.core.admin.domain.exception.AdminAccountDisabledException;
import com.reportplatform.core.admin.domain.exception.AdminAccountLockedException;
import com.reportplatform.core.admin.domain.exception.InvalidAdminCredentialsException;
import com.reportplatform.core.admin.domain.exception.TenantRequiredForAdminRoleException;
import com.reportplatform.core.shared.domain.AggregateRoot;
import com.reportplatform.core.shared.domain.vo.TenantId;
import java.time.Instant;
import java.util.Objects;

public final class Admin extends AggregateRoot {
    private final AdminId id;
    private final Username username;
    private String displayName;
    private PasswordHash passwordHash;
    private AdminRole role;
    private final TenantId tenantId; // null only for SUPER_ADMIN or legacy account awaiting assignment
    private AdminStatus status;
    private int failedAttempts;
    private Instant lockedUntil; // nullable — chỉ set khi LOCKED
    private Admin(AdminId id, Username username, String displayName, PasswordHash passwordHash,
            AdminRole role, TenantId tenantId, AdminStatus status, int failedAttempts, Instant lockedUntil) {
        this.id = Objects.requireNonNull(id, "id");
        this.username = Objects.requireNonNull(username, "username");
        this.displayName = requireNonBlank(displayName, "displayName");
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash");
        this.role = Objects.requireNonNull(role, "role");
        this.tenantId = tenantId;
        this.status = Objects.requireNonNull(status, "status");
        this.failedAttempts = failedAttempts;
        this.lockedUntil = lockedUntil;
    }
    // Tạo Admin
    public static Admin create(Username username, String displayName, PasswordHash pwd,
            AdminRole role, TenantId tenantId) {
        validateTenantScope(role, tenantId);
        Admin a = new Admin(AdminId.newId(), username, displayName, pwd, role, tenantId,
                AdminStatus.ACTIVE, 0, null);
        a.registerEvent(AdminCreatedEvent.of(a.id, username, role, tenantId));
        return a;
    }
    /* Rebuild từ persistence — KHÔNG emit event. */
    public static Admin reconstitute(AdminId id, Username username, String displayName,
            PasswordHash pwd, AdminRole role, TenantId tenantId, AdminStatus status,
            int failedAttempts, Instant lockedUntil) {
        return new Admin(id, username, displayName, pwd, role, tenantId,
                status, failedAttempts, lockedUntil);
    }
    private static void validateTenantScope(AdminRole role, TenantId tenantId) {
        if (role != AdminRole.SUPER_ADMIN && tenantId == null) {
            throw new TenantRequiredForAdminRoleException(role);
        }
    }
    // ---- Behavior ----------------------------------------------------------
    public void applyLoginAttempt(boolean matched, Instant now, LockoutPolicy policy) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(policy, "policy");
        // Auto-unlock
        if (this.status == AdminStatus.LOCKED
                && this.lockedUntil != null
                && !now.isBefore(this.lockedUntil)) {
            this.status = AdminStatus.ACTIVE;
            this.failedAttempts = 0;
            this.lockedUntil = null;
        }
        // Login khi đang khóa
        // Login tài khoản DISABLED
        switch (this.status) {
            case DISABLED -> throw new AdminAccountDisabledException(this.id);
            case LOCKED -> throw new AdminAccountLockedException(this.id);
            case ACTIVE -> {
                /* Tiếp tục */}
        }
        // Đăng nhập thành công
        if (matched) {
            this.failedAttempts = 0;
            this.lockedUntil = null;
            registerEvent(AdminLoggedInEvent.of(this.id, this.username, this.role));
            return;
        }
        // Sai mật khẩu
        this.failedAttempts++;
        registerEvent(AdminLoginFailedEvent.of(this.id, this.username, this.failedAttempts));
        // Vượt ngưỡng -> khóa tạm
        if (this.failedAttempts >= policy.maxFailedAttempts()) {
            this.status = AdminStatus.LOCKED;
            this.lockedUntil = now.plus(policy.lockoutDuration());
            registerEvent(AdminLockedEvent.of(this.id, this.username, this.lockedUntil));
        }
        throw new InvalidAdminCredentialsException();
    }
    // Đổi mật khẩu
    public void changePassword(PasswordHash newHash) {
        this.passwordHash = Objects.requireNonNull(newHash, "newHash");
        this.failedAttempts = 0;
        registerEvent(AdminPasswordChangedEvent.of(this.id));
    }
    public void rename(String newDisplayName) {
        this.displayName = requireNonBlank(newDisplayName, "displayName");
    }
    public void assignRole(AdminRole newRole) {
        AdminRole requiredRole = Objects.requireNonNull(newRole, "role");
        validateTenantScope(requiredRole, this.tenantId);
        this.role = requiredRole;
    }
    // Enable/Disable
    public void disable() {
        if (this.status == AdminStatus.DISABLED)
            return;
        AdminStatus old = this.status;
        this.status = AdminStatus.DISABLED;
        registerEvent(AdminStatusChangedEvent.of(this.id, old, AdminStatus.DISABLED));
    }
    // Enable/Disable
    public void unlock() {
        if (this.status == AdminStatus.ACTIVE) {
            this.failedAttempts = 0;
            this.lockedUntil = null;
            return;
        }
        AdminStatus old = this.status;
        this.status = AdminStatus.ACTIVE;
        this.failedAttempts = 0;
        this.lockedUntil = null;
        registerEvent(AdminStatusChangedEvent.of(this.id, old, AdminStatus.ACTIVE));
    }
    // ---- Getters -----------------------------------------------------------
    public AdminId id() { return id; }
    public Username username() { return username; }
    public String displayName() { return displayName; }
    public PasswordHash passwordHash() { return passwordHash; }
    public AdminRole role() { return role; }
    public TenantId tenantId() { return tenantId; }
    public AdminStatus status() { return status; }
    public int failedAttempts() { return failedAttempts; }
    public Instant lockedUntil() {
        return lockedUntil;
    }
    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }
}
