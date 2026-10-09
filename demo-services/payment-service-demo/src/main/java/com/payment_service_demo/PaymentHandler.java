package com.payment_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.exception.BpmnErrorException;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

@Component
public class PaymentHandler {

    private static final Logger LOG = LoggerFactory.getLogger(PaymentHandler.class);

    @JobWorker(topic = "payment-process", maxJobsActive = 5, jobTimeoutMs = 60_000L)
    public JobResult handle(
            Job job,
            @Variable("orderId") String orderId,
            @Variable("amount") BigDecimal amount) {

        LOG.info("[PAYMENT] Start: jobKey={} orderId={} amount={}",
                job.getJobKey().asLong(), orderId, amount);

        sleep(1500);

        // Demo: nếu amount kết thúc bằng .99 → PAYMENT_DECLINED
        if (amount.remainder(BigDecimal.ONE).compareTo(new BigDecimal("0.99")) == 0) {
            LOG.warn("[PAYMENT] Declined: orderId={} amount={}", orderId, amount);
            throw new BpmnErrorException(
                    "PAYMENT_DECLINED",
                    "Ngân hàng từ chối giao dịch với số tiền " + amount);
        }

        String paymentId = "PAY-" + job.getJobKey().asLong();
        LOG.info("[PAYMENT] Success: orderId={} paymentId={}", orderId, paymentId);

        return JobResult.complete(Map.of(
                "paymentId", paymentId,
                "paidAt", Instant.now().toString()));
    }

    private void sleep(long millis) {
        try { Thread.sleep(millis); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}