package com.workflowplatform.core.identityaccess.authentication.infrastructure.web.security;

import com.workflowplatform.core.identityaccess.authentication.infrastructure.security.jwt.JwtRequestAuthenticationResolver;
import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filter đánh chặn mọi HTTP Request để kiểm tra Header Authorization chứa JWT,
 * xác thực token và nạp thông tin người dùng vào Security Context.
 */
public final class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtRequestAuthenticationResolver resolver;
    private final SecurityContextActorWriter contextWriter;

    public JwtAuthenticationFilter(
            JwtRequestAuthenticationResolver resolver,
            SecurityContextActorWriter contextWriter
    ) {
        this.resolver = resolver;
        this.contextWriter = contextWriter;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. Lấy giá trị chuỗi Authorization từ HTTP Header
        String authorization = request.getHeader(AUTHORIZATION_HEADER);

        // 2. Nếu không có Header hoặc Header không bắt đầu bằng "Bearer ", cho Request đi tiếp
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Tách bỏ tiền tố "Bearer " để thu về JWT Token nguyên bản
        String rawToken = authorization.substring(BEARER_PREFIX.length()).trim();

        // 4. Nếu Token sau khi cắt bị rỗng, xóa Context cũ và cho Request đi tiếp
        if (rawToken.isEmpty()) {
            contextWriter.clear();
            filterChain.doFilter(request, response);
            return;
        }

        // 5. Tiến hành xác thực Token
        try {
            resolver.resolve(rawToken)
                    .ifPresentOrElse(
                            contextWriter::write, // Nạp ActorPrincipal vào Context nếu Token hợp lệ
                            contextWriter::clear  // Xóa sạch Context nếu Token không hợp lệ
                    );
        } catch (RuntimeException exception) {
            contextWriter.clear();
        }

        // 6. Cho phép Request đi tiếp
        filterChain.doFilter(request, response);
    }
}