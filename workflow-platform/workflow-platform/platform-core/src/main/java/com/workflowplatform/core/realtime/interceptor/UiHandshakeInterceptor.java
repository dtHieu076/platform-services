package com.workflowplatform.core.realtime.interceptor;

import com.workflowplatform.core.identityaccess.authentication.web.JwtRequestAuthenticationResolver;
import com.workflowplatform.core.shared.security.ActorPrincipal;
import com.workflowplatform.core.systemconfig.service.EnvironmentResolver;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

@Slf4j
@Component
@RequiredArgsConstructor
public class UiHandshakeInterceptor implements HandshakeInterceptor {

  public static final String ATTR_PRINCIPAL = "uiPrincipal";
  private static final String HEADER_AUTH = "Authorization";
  private static final String HEADER_ENV = "X-Environment";
  private static final String BEARER = "Bearer ";

  private final JwtRequestAuthenticationResolver jwtResolver;
  private final EnvironmentResolver environments;

  @Override
  public boolean beforeHandshake(
      ServerHttpRequest request,
      ServerHttpResponse response,
      WebSocketHandler wsHandler,
      Map<String, Object> attributes) {

    // B1: Lấy token
    String token = extractToken(request);
    if (token == null) {
      response.setStatusCode(HttpStatus.UNAUTHORIZED);
      return false;
    }

    // B2: Lấy ActorPrincipal
    Optional<ActorPrincipal> principalOpt = jwtResolver.resolve(token);
    if (principalOpt.isEmpty()) {
      log.warn("ui_ws_handshake_auth_failed reason=invalid_token");
      response.setStatusCode(HttpStatus.UNAUTHORIZED);
      return false;
    }
    ActorPrincipal principal = principalOpt.get();

    // B3: Lấy X-Environment
    String envName = extractEnvironment(request);
    if (envName == null || envName.isBlank()) {
      response.setStatusCode(HttpStatus.BAD_REQUEST);
      return false;
    }
    try {
      var envId = environments.resolve(envName);
      // Service actor (đã có env cố định) → không được "nhảy" sang env khác → 403.
      // User actor (env rỗng) → được tự do chọn env, và interceptor gán envId vào principal.
      if (principal.optionalEnvironmentId().isPresent()
          && !principal.optionalEnvironmentId().get().equals(envId)) {
        response.setStatusCode(HttpStatus.FORBIDDEN);
        return false;
      }
      principal = withEnvironment(principal, envId);
    } catch (RuntimeException e) {
      response.setStatusCode(HttpStatus.BAD_REQUEST);
      return false;
    }

    // B4: Lưu principal vào session & cho phép kết nối
    attributes.put(ATTR_PRINCIPAL, principal);
    return true;
  }

  @Override
  public void afterHandshake(
      ServerHttpRequest r, ServerHttpResponse s, WebSocketHandler h, Exception e) {
    /* no-op */
  }

  // ============================================================
  // private
  // ============================================================

  private String extractToken(ServerHttpRequest request) {
    String auth = request.getHeaders().getFirst(HEADER_AUTH);
    if (auth != null && auth.startsWith(BEARER)) return auth.substring(BEARER.length()).trim();
    // Fallback cho browser: ?access_token=...
    String query = request.getURI().getQuery();
    if (query != null) {
      for (String p : query.split("&")) {
        if (p.startsWith("access_token=")) return p.substring("access_token=".length());
      }
    }
    return null;
  }

  private ActorPrincipal withEnvironment(ActorPrincipal actor, java.util.UUID envId) {
    if (actor.environmentId() != null) return actor;
    return new ActorPrincipal(
        actor.actorType(),
        actor.actorId(),
        actor.email(),
        envId,
        actor.roles(),
        actor.teamScopeIds());
  }

  private String extractEnvironment(ServerHttpRequest request) {
    // 1. Ưu tiên header (nếu client là tool có thể set header như wscat)
    String header = request.getHeaders().getFirst("X-Environment");
    if (header != null && !header.isBlank()) return header;

    // 2. Fallback query param (browser buộc phải dùng cách này)
    String query = request.getURI().getQuery();
    if (query != null) {
      for (String p : query.split("&")) {
        if (p.startsWith("environment=")) {
          return java.net.URLDecoder.decode(
              p.substring("environment=".length()), java.nio.charset.StandardCharsets.UTF_8);
        }
      }
    }
    return null;
  }
}
