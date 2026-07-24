package com.reportplatform.core.security.model;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Security principal cho consumer/provider (API key).
 * Giữ tenantId + code (consumerCode | providerCode) + role — KHÔNG ôm JPA
 * entity.
 */
public final class AuthenticatedTenant implements UserDetails {

    private final UUID tenantId;
    private final String code; // consumerCode hoặc providerCode
    private final String role; // CONSUMER | PROVIDER

    public AuthenticatedTenant(UUID tenantId, String code, String role) {
        this.tenantId = tenantId;
        this.code = code;
        this.role = role;
    }

    public UUID tenantId() {
        return tenantId;
    }

    public String role() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return code;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    } // active đã check trong use case
}