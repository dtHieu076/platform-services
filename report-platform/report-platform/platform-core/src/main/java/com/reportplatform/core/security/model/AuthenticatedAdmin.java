package com.reportplatform.core.security.model;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/**
 * Security principal cho admin (JWT stateless).
 * Chỉ giữ "auth snapshot" (id, username, role) — KHÔNG ôm JPA entity / aggregate,
 * và KHÔNG phụ thuộc admin.domain (dùng SecurityRole của chính security).
 */
public final class AuthenticatedAdmin implements UserDetails {
    private final UUID adminId;
    private final String username;
    private final SecurityRole role;
    private final UUID tenantId;
    public AuthenticatedAdmin(UUID adminId, String username, SecurityRole role, UUID tenantId) {
        this.adminId = adminId;
        this.username = username;
        this.role = role;
        this.tenantId = tenantId;
    }
    public UUID adminId() { return adminId; }
    public SecurityRole role() { return role; }
    public UUID tenantId() { return tenantId; }
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }
    @Override public String getPassword() { return ""; }        // stateless JWT
    @Override public String getUsername() { return username; }
    @Override public boolean isAccountNonExpired() { return true; }
    @Override public boolean isAccountNonLocked() { return true; }
    @Override public boolean isCredentialsNonExpired() { return true; }
    @Override public boolean isEnabled() { return true; }       // đã check khi cấp token
}
