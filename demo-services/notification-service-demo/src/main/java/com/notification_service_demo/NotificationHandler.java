package com.notification_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class NotificationHandler {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationHandler.class);

    private final OrderWebSocketHandler ws;

    public NotificationHandler(OrderWebSocketHandler ws) {
        this.ws = ws;
    }

    // ────────────────────────────────────────────────────────────
    // Mode 1 — PAYMENT_LINK (topic riêng)
    // ────────────────────────────────────────────────────────────
    @JobWorker(topic = "notification-payment-link", maxJobsActive = 5, jobTimeoutMs = 30_000L)
    public JobResult handlePaymentLink(Job job) {
        String orderId = job.getString("orderId", "N/A");
        String customerEmail = job.getString("customerEmail", "unknown@example.com");
        String paymentUrl = job.getString("paymentUrl", null);
        String qrCode = job.getString("qrCode", null);
        String amount = job.getString("amount", null);

        if (paymentUrl == null || paymentUrl.isBlank()) {
            LOG.error("[NOTIFICATION][PAYMENT_LINK] missing paymentUrl orderId={} jobKey={}",
                    orderId, job.getJobKey().asLong());
            return JobResult.fail("paymentUrl missing for order " + orderId);
        }

        LOG.info("[NOTIFICATION][PAYMENT_LINK] to={} orderId={} url={} qrCodePresent={}",
                customerEmail, orderId, paymentUrl, qrCode != null);

        sendEmail(customerEmail,
                "Link thanh toán cho đơn " + orderId,
                "Vui lòng thanh toán tại: " + paymentUrl);

        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", orderId);
        payload.put("paymentUrl", paymentUrl);
        payload.put("checkoutUrl", paymentUrl);
        payload.put("qrCode", qrCode);
        if (amount != null) {
            payload.put("amount", amount);
        }
        payload.put("occurredAt", Instant.now().toString());

        ws.publish(orderId, "payment-ready", payload);

        return JobResult.complete(Map.of(
                "notificationType", "PAYMENT_LINK",
                "notificationStatus", "sent",
                "notificationSentAt", Instant.now().toString()));
    }

    // ────────────────────────────────────────────────────────────
    // Mode 2 — ORDER_CONFIRMED (topic riêng)
    // ────────────────────────────────────────────────────────────
    @JobWorker(topic = "notification-order-confirmed", maxJobsActive = 5, jobTimeoutMs = 30_000L)
    public JobResult handleOrderConfirmed(Job job) {
        String orderId = job.getString("orderId", "N/A");
        String customerEmail = job.getString("customerEmail", "unknown@example.com");
        String trackingNumber = job.getString("trackingNumber", null);

        if (trackingNumber == null || trackingNumber.isBlank()) {
            LOG.error("[NOTIFICATION][ORDER_CONFIRMED] missing trackingNumber orderId={} jobKey={}",
                    orderId, job.getJobKey().asLong());
            return JobResult.fail("trackingNumber missing for order " + orderId);
        }

        LOG.info("[NOTIFICATION][ORDER_CONFIRMED] to={} orderId={} tracking={}",
                customerEmail, orderId, trackingNumber);

        sendEmail(customerEmail,
                "Đơn hàng " + orderId + " đã được xác nhận",
                "Mã vận đơn của bạn: " + trackingNumber);

        ws.publish(orderId, "order-completed", Map.of(
                "orderId", orderId,
                "trackingNumber", trackingNumber,
                "status", "COMPLETED",
                "occurredAt", Instant.now().toString()));

        return JobResult.complete(Map.of(
                "notificationType", "ORDER_CONFIRMED",
                "notificationStatus", "sent",
                "notificationSentAt", Instant.now().toString()));
    }

    // ────────────────────────────────────────────────────────────
    // Mode 3 — PAYMENT_FAILED (topic riêng)
    // ────────────────────────────────────────────────────────────
    @JobWorker(topic = "notification-payment-failed", maxJobsActive = 3, jobTimeoutMs = 30_000L)
    public JobResult handlePaymentFailed(Job job) {
        String orderId = job.getString("orderId", "N/A");
        String customerEmail = job.getString("customerEmail", "unknown@example.com");
        String errorMessage = job.getString("errorMessage", null);

        LOG.info("[NOTIFICATION][PAYMENT_FAILED] to={} orderId={} reason={}",
                customerEmail, orderId, errorMessage);

        sendEmail(customerEmail,
                "Thanh toán thất bại cho đơn " + orderId,
                errorMessage != null ? errorMessage : "Giao dịch không thành công");

        Map<String, Object> failedPayload = new HashMap<>();
        failedPayload.put("orderId", orderId);
        failedPayload.put("status", "FAILED");
        failedPayload.put("occurredAt", Instant.now().toString());
        if (errorMessage != null) {
            failedPayload.put("message", errorMessage);
        }

        ws.publish(orderId, "order-failed", failedPayload);

        return JobResult.complete(Map.of(
                "notificationType", "PAYMENT_FAILED",
                "notificationStatus", "sent",
                "notificationSentAt", Instant.now().toString()));
    }

    private void sendEmail(String to, String subject, String body) {
        LOG.info("[EMAIL] to={} subject='{}' body='{}'", to, subject, body);
    }
}