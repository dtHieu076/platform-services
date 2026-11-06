package com.fraud_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Map;

@Component
public class FraudHandler {

    private static final Logger LOG = LoggerFactory.getLogger(FraudHandler.class);
    private static final BigDecimal FRAUD_THRESHOLD = new BigDecimal("10000000"); // 10 triệu

    @JobWorker(topic = "fraud-check", maxJobsActive = 5, jobTimeoutMs = 30_000L)
    public JobResult handle(
            Job job,
            @Variable("orderId") String orderId,
            @Variable("customerId") String customerId,
            @Variable("amount") BigDecimal amount) {

        LOG.info("[FRAUD] Start: jobKey={} orderId={} customerId={} amount={}",
                job.getJobKey().asLong(), orderId, customerId, amount);

        boolean fraudPassed = amount.compareTo(FRAUD_THRESHOLD) <= 0;
        int fraudScore = fraudPassed ? 10 : 90;

        LOG.info("[FRAUD] Result: orderId={} fraudPassed={} fraudScore={}",
                orderId, fraudPassed, fraudScore);

        // test tạo lỗi
        try {
            Thread.sleep(30_000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return JobResult.fail("Interrupted during sleep");
        }

        return JobResult.complete(Map.of(
                "fraudPassed", fraudPassed,
                "fraudScore", fraudScore));
    }
}