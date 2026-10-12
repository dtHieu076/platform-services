package com.workflowplatform.core.realtime.config;

import com.workflowplatform.core.realtime.UiWebSocketHandler;
import com.workflowplatform.core.realtime.interceptor.UiHandshakeInterceptor;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class UiRealtimeConfig implements WebSocketConfigurer {

  private final UiWebSocketHandler handler;
  private final UiHandshakeInterceptor interceptor;

  @Override
  public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
    registry
        .addHandler(handler, "/api/v1/ui/ws")
        .addInterceptors(interceptor)
        // KHÔNG dùng "*" ở production — set origin cụ thể
        .setAllowedOriginPatterns("http://localhost:4200", "https://*.yourplatform.com");
  }
}


