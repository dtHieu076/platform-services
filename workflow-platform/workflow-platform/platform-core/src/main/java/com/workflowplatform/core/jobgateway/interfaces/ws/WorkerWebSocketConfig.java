package com.workflowplatform.core.jobgateway.interfaces.ws;

import com.workflowplatform.core.jobgateway.infrastructure.ws.ApiKeyHandshakeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WorkerWebSocketConfig implements WebSocketConfigurer {

  private final WorkerWebSocketHandler handler;
  private final ApiKeyHandshakeInterceptor authInterceptor;

  @Override
  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    registry
        .addHandler(handler, "/api/v1/sdk/workers/ws")
        .addInterceptors(authInterceptor)
        .setAllowedOriginPatterns("*");
  }
}
