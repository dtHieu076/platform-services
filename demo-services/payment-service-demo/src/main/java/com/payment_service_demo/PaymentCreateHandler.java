package com.payment_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.payos.PayOS;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest;
import vn.payos.model.v2.paymentRequests.CreatePaymentLinkResponse;
import vn.payos.model.v2.paymentRequests.PaymentLinkItem;

@Component
public class PaymentCreateHandler {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentCreateHandler.class);
    private static final int PAYOS_DESCRIPTION_MAX = 25;

    private final PayOS payOS;

    @Value("${payos.return-url}")
    private String returnUrl;

    @Value("${payos.cancel-url}")
    private String cancelUrl;

    public PaymentCreateHandler(PayOS payOS) {
        this.payOS = payOS;
    }

    @JobWorker(topic = "payment-create", maxJobsActive = 5, jobTimeoutMs = 60_000L)
    public JobResult handle(
            Job job,
            @Variable("orderId") String orderId,
            @Variable("amount") BigDecimal amount,
            @Variable(value = "customerEmail", required = false, defaultValue = "unknown@example.com") String customerEmail) {

        LOG.info("[PAYMENT-CREATE] Start: jobKey={} orderId={} amount={} email={}",
                job.getJobKey().asLong(), orderId, amount, customerEmail);

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Số tiền không hợp lệ cho order " + orderId + ": " + amount);
        }

        // FIX #6 — check overflow trước khi cast long (v2 dùng long)
        if (amount.compareTo(new BigDecimal(Integer.MAX_VALUE)) > 0) {
            throw new IllegalArgumentException(
                    "Amount " + amount + " vượt PayOS limit (2,147,483,647 VND) cho order " + orderId);
        }

        long orderCode = generateOrderCode();
        LOG.info("[PAYMENT-CREATE] orderCode={} orderId={}", orderCode, orderId);

        try {
            // FIX #7 — separator ? hoặc & cho URL
            String effectiveReturnUrl = appendOrderId(returnUrl, orderId);
            String effectiveCancelUrl = appendOrderId(cancelUrl, orderId);

            // FIX #3 — description ≤ 25 ký tự
            String description = buildSafeDescription(orderId);

            // SDK v2.0.1 sử dụng CreatePaymentLinkRequest và PaymentLinkItem
            PaymentLinkItem item = PaymentLinkItem.builder()
                    .name("Don hang " + orderId)
                    .quantity(1)
                    .price(amount.longValue())
                    .build();

            CreatePaymentLinkRequest paymentRequest = CreatePaymentLinkRequest.builder()
                    .orderCode(orderCode)
                    .amount(amount.longValue()) // v2 yêu cầu long
                    .description(description)
                    .returnUrl(effectiveReturnUrl)
                    .cancelUrl(effectiveCancelUrl)
                    .items(List.of(item))
                    .build();

            // Gọi API theo chuẩn v2
            CreatePaymentLinkResponse response = payOS.paymentRequests().create(paymentRequest);

            // v2 sẽ throw Exception nếu lỗi, nếu tới đây là thành công
            LOG.info("[PAYMENT-CREATE] Success: orderId={} orderCode={} url={}",
                    orderId, orderCode, response.getCheckoutUrl());

            Map<String, Object> result = new HashMap<>();
            result.put("paymentUrl", response.getCheckoutUrl());
            result.put("paymentLinkId", response.getPaymentLinkId());
            result.put("payosOrderCode", String.valueOf(orderCode));
            result.put("paymentProvider", "payos");
            result.put("paymentCreatedAt", java.time.Instant.now().toString());
            return JobResult.complete(result);

        } catch (Exception e) {
            LOG.error("[PAYMENT-CREATE] Failed: orderId={} error={}", orderId, e.getMessage(), e);
            throw new RuntimeException("PayOS createPaymentLink failed for order " + orderId, e);
        }
    }

    private static long generateOrderCode() {
        long timestampMs = System.currentTimeMillis();
        int randomSuffix = ThreadLocalRandom.current().nextInt(10);
        return timestampMs * 10 + randomSuffix;
    }

    private static String appendOrderId(String baseUrl, String orderId) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return baseUrl;
        }
        String sep = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + sep + "orderId=" + orderId;
    }

    private static String buildSafeDescription(String orderId) {
        String raw = "Thanh toan " + orderId;
        if (raw.length() <= PAYOS_DESCRIPTION_MAX) {
            return raw;
        }
        // Giữ tối đa 25 ký tự, ưu tiên prefix "TT " + tail của orderId để còn nhận diện
        return "TT " + orderId.substring(Math.max(0, orderId.length() - (PAYOS_DESCRIPTION_MAX - 3)));
    }
}