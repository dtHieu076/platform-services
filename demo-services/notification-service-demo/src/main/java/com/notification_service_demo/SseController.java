package com.notification_service_demo;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * SSE endpoint cho storefront subscribe trạng thái đơn hàng.
 *
 * <p><b>Client:</b>
 * <pre>
 *   const es = new EventSource('http://localhost:8085/sse/orders/ORD-xxx');
 *   es.addEventListener('payment-ready', ev => {
 *     const data = JSON.parse(ev.data);
 *     window.location.href = data.paymentUrl;
 *   });
 *   es.addEventListener('order-completed', ev => { ... });
 *   es.addEventListener('order-failed', ev => { ... });
 * </pre>
 *
 * <p><b>Security:</b> {@code @CrossOrigin(originPatterns = "*")} chỉ dùng cho demo.
 * Production phải whitelist origin cụ thể (vd {@code https://store.example.com}).
 */
@RestController
@RequestMapping("/sse")
@CrossOrigin(originPatterns = "*")
public class SseController {

  private final SseEmitterRegistry registry;

  public SseController(SseEmitterRegistry registry) {
    this.registry = registry;
  }

  @GetMapping(value = "/orders/{orderId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter subscribe(@PathVariable String orderId) {
    return registry.register(orderId);
  }
}