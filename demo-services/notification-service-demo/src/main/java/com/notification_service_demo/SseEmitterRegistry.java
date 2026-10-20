package com.notification_service_demo;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Quản lý các SSE connection đang mở, key = orderId.
 *
 * <p><b>Thread-safety:</b> dùng {@link ConcurrentHashMap} + {@link CopyOnWriteArrayList}
 * để cho phép register/unregister/publish đồng thời từ nhiều thread.
 *
 * <p><b>Vòng đời:</b> emitter tự remove khỏi registry khi complete / timeout / error.
 */
@Component
public class SseEmitterRegistry {

  private static final Logger LOG = LoggerFactory.getLogger(SseEmitterRegistry.class);

  private final Map<String, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

  @Value("${sse.timeout-ms:300000}")
  private long timeoutMs;

  /** Đăng ký connection mới cho orderId. Trả về emitter cho controller gửi xuống browser. */
  public SseEmitter register(String orderId) {
    SseEmitter emitter = new SseEmitter(timeoutMs);

    emitters.computeIfAbsent(orderId, k -> new CopyOnWriteArrayList<>()).add(emitter);

    emitter.onCompletion(() -> remove(orderId, emitter, "completed"));
    emitter.onTimeout(() -> remove(orderId, emitter, "timeout"));
    emitter.onError(e -> remove(orderId, emitter, "error"));

    int total = emitters.getOrDefault(orderId, List.of()).size();
    LOG.info("[SSE] registered orderId={} totalForOrder={}", orderId, total);
    return emitter;
  }

  /**
   * Phát event đến tất cả connection đang mở của orderId.
   * Đóng connection sau khi phát (event kiểu "terminal" — chỉ gửi 1 lần).
   *
   * @param eventName tên event — client phải addEventListener(eventName, ...)
   * @param payload   object sẽ được serialize thành JSON
   */
  public void publishAndClose(String orderId, String eventName, Object payload) {
    List<SseEmitter> list = emitters.get(orderId);
    if (list == null || list.isEmpty()) {
      LOG.info("[SSE] publish skip: no subscriber orderId={} event={}", orderId, eventName);
      return;
    }

    int sent = 0;
    for (SseEmitter emitter : list) {
      try {
        emitter.send(
            SseEmitter.event()
                .name(eventName)
                .data(payload, org.springframework.http.MediaType.APPLICATION_JSON));
        emitter.complete();
        sent++;
      } catch (Exception e) {
        LOG.warn("[SSE] send failed orderId={} event={} error={}",
            orderId, eventName, e.getMessage());
        remove(orderId, emitter, "send-failed");
      }
    }

    LOG.info("[SSE] published event={} orderId={} recipients={}/{}",
        eventName, orderId, sent, list.size());
  }

  private void remove(String orderId, SseEmitter emitter, String reason) {
    List<SseEmitter> list = emitters.get(orderId);
    if (list != null) {
      list.remove(emitter);
      if (list.isEmpty()) {
        emitters.remove(orderId);
      }
    }
    LOG.debug("[SSE] removed orderId={} reason={} remaining={}",
        orderId, reason, list == null ? 0 : list.size());
  }

  /** Số connection đang mở — dùng cho health/metrics. */
  public int activeConnections() {
    return emitters.values().stream().mapToInt(List::size).sum();
  }
}