package com.inventory_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.exception.BpmnErrorException;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class InventoryHandler {

    private static final Logger LOG = LoggerFactory.getLogger(InventoryHandler.class);

    /** SKU demo — luôn hết hàng để test BPMN Error. */
    private static final String OUT_OF_STOCK_SKU = "SKU-Z";

    @JobWorker(topic = "inventory-check", maxJobsActive = 5, jobTimeoutMs = 30_000L)
    public JobResult handle(
            Job job,
            @Variable("orderId") String orderId) {

        Object rawItems = job.getVariables().get("items");
        LOG.info("[INVENTORY] Start: jobKey={} orderId={} items={}",
                job.getJobKey().asLong(), orderId, rawItems);

        sleep(500);

        if (rawItems instanceof List<?> items) {
            for (Object item : items) {
                if (item instanceof Map<?, ?> itemMap) {
                    String sku = String.valueOf(itemMap.get("sku"));
                    if (OUT_OF_STOCK_SKU.equals(sku)) {
                        LOG.warn("[INVENTORY] Out of stock: orderId={} sku={}", orderId, sku);
                        throw new BpmnErrorException(
                                "OUT_OF_STOCK",
                                "SKU " + sku + " hiện đã hết hàng");
                    }
                }
            }
        }

        String reservationId = "RES-" + job.getJobKey().asLong();
        LOG.info("[INVENTORY] Reserved: orderId={} reservationId={}", orderId, reservationId);

        return JobResult.complete(Map.of(
                "stockReserved", true,
                "reservationId", reservationId));
    }

    private void sleep(long millis) {
        try { Thread.sleep(millis); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}