package com.workflowplatform.core.integration.infrastructure.web.security;

import com.workflowplatform.core.integration.infrastructure.security.apikey.ApiKeyRequestAuthenticationResolver;
import com.workflowplatform.core.platform.security.context.SecurityContextActorWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Filter đánh chặn mọi HTTP Request để kiểm tra Header "X-Api-Key", xác thực API Key của dịch vụ
 * tích hợp và nạp thông tin Service Actor vào Security Context.
 */
public final class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

  private static final String API_KEY_HEADER = "X-Api-Key";
  private static final String WS_PATH = "/api/v1/sdk/workers/ws";
  private static final String UPGRADE_HEADER = "Upgrade";

  private final ApiKeyRequestAuthenticationResolver resolver;
  private final SecurityContextActorWriter contextWriter;

  public ApiKeyAuthenticationFilter(
      ApiKeyRequestAuthenticationResolver resolver, SecurityContextActorWriter contextWriter) {
    this.resolver = resolver;
    this.contextWriter = contextWriter;
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
      throws ServletException, IOException {

    // 1. Lấy giá trị API Key từ HTTP Header "X-Api-Key"
    String rawApiKey = request.getHeader(API_KEY_HEADER);

    // Bỏ qua WS handshake — để HandshakeInterceptor lo auth
    if (request.getRequestURI().startsWith(WS_PATH)
        && "websocket".equalsIgnoreCase(request.getHeader(UPGRADE_HEADER))) {
      filterChain.doFilter(request, response);
      return;
    }

    // 2. Nếu không tìm thấy Header hoặc giá trị bị rỗng, bỏ qua và cho Request đi tiếp
    if (rawApiKey == null || rawApiKey.isBlank()) {
      filterChain.doFilter(request, response);
      return;
    }

    // 3. Tiến hành giải mã và xác thực API Key
    try {
      resolver
          .resolve(rawApiKey.trim())
          .ifPresentOrElse(
              contextWriter::write, // Nạp Service ActorPrincipal vào Context nếu API Key hợp lệ
              contextWriter::clear // Xóa sạch Context nếu API Key không hợp lệ
              );
    } catch (RuntimeException exception) {
      contextWriter.clear();
    }

    // 4. Cho phép Request đi tiếp sang Filter tiếp theo hoặc Controller
    filterChain.doFilter(request, response);
  }
}
