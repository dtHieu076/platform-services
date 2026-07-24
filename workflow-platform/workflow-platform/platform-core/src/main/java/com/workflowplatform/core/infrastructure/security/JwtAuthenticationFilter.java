package com.workflowplatform.core.infrastructure.security;

import com.workflowplatform.core.user.UserRepository;
import com.workflowplatform.core.user.UserEntity;
import com.workflowplatform.core.user.UserRoleRepository;
import com.workflowplatform.core.user.UserTeamScopeRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Authenticates AdminUI requests carrying "Authorization: Bearer <jwt>".
 * On success, sets a {@link CurrentUser} as the Authentication principal.
 * Requests without a bearer token (e.g. /sdk/** endpoints) simply pass
 * through unauthenticated here and are handled by
 * {@link ApiKeyAuthenticationFilter}.
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserTeamScopeRepository userTeamScopeRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring("Bearer ".length());

        try { // <-- BỌC KHỐI TRY-CATCH NÀY
            JwtService.Claims claims = jwtService.parse(token);
            UserEntity userEntity = userRepository.findById(claims.userId()).orElse(null);
            if (userEntity != null && userEntity.getDeletedAt() == null) {
                Set<String> roles = userRoleRepository.findRoleNamesByUserId(claims.userId());
                Set<UUID> teamIds = userTeamScopeRepository.findTeamIdsByUserId(claims.userId());

                CurrentUser currentUser = new CurrentUser(claims.userId(), claims.email(), roles, teamIds);
                List<SimpleGrantedAuthority> authorities = roles.stream()
                        .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                        .collect(Collectors.toList());
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        currentUser, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            // Ghi nhận lỗi thầm lặng và cho phép đi tiếp không xác thực,
            // để Spring Security tự động chặn lại và trả về 401 hợp lệ.
        }

        filterChain.doFilter(request, response);
    }
}
