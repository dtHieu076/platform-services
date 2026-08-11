package com.reportplatform.core.security.filter;

import com.reportplatform.core.platform.security.crypto.JwtTokenProvider;
import com.reportplatform.core.security.model.AuthenticatedAdmin;
import com.reportplatform.core.security.model.SecurityRole;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Xác thực admin bằng JWT — hoàn toàn stateless.
 *
 * <p>KHÔNG tự parse thư viện JWT và KHÔNG tự giữ secret nữa: uỷ thác cho
 * {@link JwtTokenProvider} ở tầng platform (nguồn secret + parse DUY NHẤT).
 * Đọc claim đúng theo cách token được phát hành: subject=adminId,
 * claim "username", claim "role".
 */
@Component
public class AdminJwtAuthFilter extends OncePerRequestFilter {
    private final JwtTokenProvider jwtTokenProvider;
    public AdminJwtAuthFilter(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = Objects.requireNonNull(jwtTokenProvider);
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = authHeader.substring(7);
        try {
            Claims claims = jwtTokenProvider.parse(token);
            UUID adminId    = UUID.fromString(claims.getSubject());
            String username = claims.get("username", String.class);
            SecurityRole role = SecurityRole.valueOf(claims.get("role", String.class));
            String tenantClaim = claims.get("tenantId", String.class);
            UUID tenantId = tenantClaim == null ? null : UUID.fromString(tenantClaim);
            if (role != SecurityRole.SUPER_ADMIN && tenantId == null) {
                throw new IllegalArgumentException("Tenant-scoped admin token is missing tenantId");
            }
            if (username != null
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                AuthenticatedAdmin principal = new AuthenticatedAdmin(adminId, username, role, tenantId);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                principal, null, principal.getAuthorities());
                authentication.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception e) {
            // Token không hợp lệ → proceed stateless, security chain sẽ từ chối sau.
        }
        filterChain.doFilter(request, response);
    }
}
