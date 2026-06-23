package com.reportplatform.core.infrastructure.security.model;

import com.reportplatform.core.tenant.TenantEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

public class AuthenticatedTenant implements UserDetails {

    private final TenantEntity tenant;
    private final String apiKeyPrefix;
    private final String role; // CONSUMER or PROVIDER

    public AuthenticatedTenant(TenantEntity tenant, String apiKeyPrefix, String role) {
        this.tenant = tenant;
        this.apiKeyPrefix = apiKeyPrefix;
        this.role = role;
    }

    public TenantEntity getTenant() {
        return tenant;
    }

    public String getApiKeyPrefix() {
        return apiKeyPrefix;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return tenant.getTenantCode();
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
        return tenant.getStatus() == TenantEntity.TenantStatus.ACTIVE;
    }
}
