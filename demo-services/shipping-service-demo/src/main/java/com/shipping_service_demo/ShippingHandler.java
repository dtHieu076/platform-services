package com.shipping_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

@Component
public class ShippingHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ShippingHandler.class);

    @JobWorker(topic = "shipping-create", maxJobsActive = 5, jobTimeoutMs = 60_000L)
    public JobResult handle(
            Job job,
            @Variable("orderId") String orderId,
            @Variable(value = "shippingAddress", required = false, defaultValue = "N/A") String shippingAddress) {

        LOG.info("[SHIPPING] Start: jobKey={} orderId={} address={}",
                job.getJobKey().asLong(), orderId, shippingAddress);

        sleep(1000);

        String shipmentId = "SHP-" + job.getJobKey().asLong();
        String trackingNumber = "TRK" + System.currentTimeMillis();
        String estimatedDelivery = LocalDate.now().plusDays(3).toString();

        LOG.info("[SHIPPING] Created: orderId={} shipmentId={} tracking={} eta={}",
                orderId, shipmentId, trackingNumber, estimatedDelivery);

        return JobResult.complete(Map.of(
                "shipmentId", shipmentId,
                "trackingNumber", trackingNumber,
                "estimatedDelivery", estimatedDelivery));
    }

    private void sleep(long millis) {
        try { Thread.sleep(millis); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}