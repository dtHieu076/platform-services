package com.notification_service_demo;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class OrderWebSocketHandler extends TextWebSocketHandler {

    private static final Logger LOG = LoggerFactory.getLogger(OrderWebSocketHandler.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final Map<String, Set<WebSocketSession>> sessionsByOrder = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> ordersBySession = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        LOG.info("[WS] connected sessionId={}", session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Map<?, ?> payload = MAPPER.readValue(message.getPayload(), Map.class);
        String action = String.valueOf(payload.get("action"));
        if (!"subscribe".equals(action)) {
            LOG.warn("[WS] unknown action sessionId={} action={}", session.getId(), action);
            return;
        }
        Object rawOrderId = payload.get("orderId");
        if (rawOrderId == null || String.valueOf(rawOrderId).isBlank()) {
            LOG.warn("[WS] subscribe without orderId sessionId={}", session.getId());
            return;
        }
        String orderId = String.valueOf(rawOrderId);

        sessionsByOrder.computeIfAbsent(orderId, k -> ConcurrentHashMap.newKeySet()).add(session);
        ordersBySession.computeIfAbsent(session.getId(), k -> ConcurrentHashMap.newKeySet()).add(orderId);

        LOG.info("[WS] subscribed sessionId={} orderId={} totalForOrder={}",
                session.getId(), orderId, sessionsByOrder.get(orderId).size());

        // Ack (tùy chọn — frontend có thể dùng để log/debug)
        sendJson(session, Map.of("event", "subscribed", "data", Map.of("orderId", orderId)));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Set<String> orders = ordersBySession.remove(session.getId());
        if (orders != null) {
            for (String orderId : orders) {
                Set<WebSocketSession> set = sessionsByOrder.get(orderId);
                if (set != null) {
                    set.remove(session);
                    if (set.isEmpty()) sessionsByOrder.remove(orderId);
                }
            }
        }
        LOG.info("[WS] closed sessionId={} status={}", session.getId(), status);
    }

    /** Gửi event tới mọi session đang subscribe orderId. Không đóng session. */
    public void publish(String orderId, String event, Object payload) {
        Set<WebSocketSession> sessions = sessionsByOrder.get(orderId);
        if (sessions == null || sessions.isEmpty()) {
            LOG.info("[WS] publish skip: no subscriber orderId={} event={}", orderId, event);
            return;
        }
        Map<String, Object> frame = Map.of("event", event, "data", payload);
        int sent = 0;
        for (WebSocketSession s : sessions) {
            if (sendJson(s, frame)) sent++;
        }
        LOG.info("[WS] published event={} orderId={} recipients={}/{}",
                event, orderId, sent, sessions.size());
    }

    private boolean sendJson(WebSocketSession session, Object frame) {
        try {
            String text = MAPPER.writeValueAsString(frame);
            // WebSocketSession không thread-safe → cần lock khi publish từ worker thread
            synchronized (session) {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(text));
                    return true;
                }
            }
        } catch (Exception e) {
            LOG.warn("[WS] send failed sessionId={} error={}", session.getId(), e.getMessage());
        }
        return false;
    }
}