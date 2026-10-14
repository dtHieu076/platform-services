package com.workflowplatform.core.inboundwebhook;

import com.workflowplatform.core.inboundwebhook.service.WebhookInboundService;
import com.workflowplatform.core.inboundwebhook.service.WebhookInboundService.InboundWebhookRequest;
import com.workflowplatform.core.inboundwebhook.service.WebhookInboundService.InboundWebhookResult;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public endpoint — bên thứ 3 gọi vào. Không yêu cầu JWT.
 *
 * <p>URL pattern: POST /api/v1/hooks/{endpointId}/{pathSecret}
 *
 * <p>Response body luôn rỗng — HTTP status code chứa toàn bộ ngữ nghĩa. Không trả message nội bộ để
 * tránh leak thông tin.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/hooks")
public class WebhookInboundController {

  private final WebhookInboundService inboundService;

  @PostMapping("/{endpointId}/{pathSecret}")
  public ResponseEntity<Void> receive(
      @PathVariable String endpointId,
      @PathVariable String pathSecret,
      @RequestBody(required = false) String rawBody,
      HttpServletRequest http) {

    InboundWebhookRequest request =
        new InboundWebhookRequest(
            endpointId,
            pathSecret,
            http.getMethod(),
            resolveClientIp(http),
            http.getHeader("User-Agent"),
            extractHeaders(http),
            rawBody == null ? "" : rawBody);

    try {
      InboundWebhookResult result = inboundService.receive(request);
      return ResponseEntity.status(HttpStatus.valueOf(result.httpStatus())).build();
    } catch (RuntimeException e) {
      // Không leak lỗi nội bộ. Trả 500 opaque để bên thứ 3 retry.
      log.error(
          "inbound_webhook_unhandled_error endpointId={} error={}", endpointId, e.getMessage(), e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  // ============================================================
  // PRIVATE
  // ============================================================

  private String resolveClientIp(HttpServletRequest request) {
    String xff = request.getHeader("X-Forwarded-For");
    if (xff != null && !xff.isBlank()) {
      return xff.split(",")[0].trim();
    }
    return request.getRemoteAddr();
  }

  /** Trả về map header với key lowercase (để tra cứu không phân biệt case). */
  private Map<String, String> extractHeaders(HttpServletRequest request) {
    Map<String, String> result = new LinkedHashMap<>();
    Enumeration<String> names = request.getHeaderNames();
    if (names == null) {
      return Collections.emptyMap();
    }
    while (names.hasMoreElements()) {
      String name = names.nextElement();
      String value = request.getHeader(name);
      if (name != null && value != null) {
        result.putIfAbsent(name.toLowerCase(), value);
      }
    }
    return result;
  }
}
