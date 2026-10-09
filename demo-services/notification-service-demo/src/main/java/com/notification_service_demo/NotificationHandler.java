package com.notification_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;

/**
 * Notification Service — dùng chung cho 2 điểm trong BPMN:
 *   1. Sau khi shipment tạo xong → gửi xác nhận đơn hàng.
 *   2. Khi payment bị declined → gửi thông báo thất bại.
 *
 * Phân biệt bằng cách kiểm tra variables:
 *   - Có `trackingNumber` → ORDER_CONFIRMED
 *   - Không có `paymentId` → PAYMENT_FAILED
 */
@Component
public class NotificationHandler {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationHandler.class);

    @JobWorker(topic = "notification-send", maxJobsActive = 5, jobTimeoutMs = 30_000L)
    public JobResult handle(Job job) {

        String orderId = job.getString("orderId", "N/A");
        String customerEmail = job.getString("customerEmail", "unknown@example.com");
        String trackingNumber = job.getString("trackingNumber", null);
        String paymentId = job.getString("paymentId", null);

        sleep(300);

        String type;
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            type = "ORDER_CONFIRMED";
            LOG.info("[NOTIFICATION][{}] to={} orderId={} tracking={}",
                    type, customerEmail, orderId, trackingNumber);
        } else if (paymentId == null || paymentId.isBlank()) {
            type = "PAYMENT_FAILED";
            LOG.info("[NOTIFICATION][{}] to={} orderId={} reason=payment declined",
                    type, customerEmail, orderId);
        } else {
            type = "GENERIC";
            LOG.info("[NOTIFICATION][{}] to={} orderId={}",
                    type, customerEmail, orderId);
        }

        return JobResult.complete(Map.of(
                "notificationType", type,
                "notificationStatus", "sent",
                "notificationSentAt", Instant.now().toString()));
    }

    private void sleep(long millis) {
        try { Thread.sleep(millis); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}