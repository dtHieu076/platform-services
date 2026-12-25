package com.fraud_service_demo;

import com.workflowplatform.sdk.annotation.JobWorker;
import com.workflowplatform.sdk.annotation.Variable;
import com.workflowplatform.sdk.api.model.Job;
import com.workflowplatform.sdk.api.result.JobResult;
import com.workflowplatform.sdk.worker.context.JobLogCapture;
import java.math.BigDecimal;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class FraudHandler {

  private static final Logger LOG = LoggerFactory.getLogger(FraudHandler.class);
  private static final BigDecimal FRAUD_THRESHOLD = new BigDecimal("10000000");

  @JobWorker(topic = "fraud-check", maxJobsActive = 5, jobTimeoutMs = 30_000L)
  public JobResult handle(
      Job job,
      @Variable("orderId") String orderId,
      @Variable("customerId") String customerId,
      @Variable("amount") BigDecimal amount) {

    long jobKey = job.getJobKey().asLong();

    String startLog =
        "[FRAUD] Start: jobKey="
            + jobKey
            + " orderId="
            + orderId
            + " customerId="
            + customerId
            + " amount="
            + amount;

    LOG.info(startLog);
    JobLogCapture.info(startLog);

    boolean fraudPassed = amount.compareTo(FRAUD_THRESHOLD) <= 0;
    int fraudScore = fraudPassed ? 10 : 90;

    String resultLog =
        "[FRAUD] Result: orderId="
            + orderId
            + " fraudPassed="
            + fraudPassed
            + " fraudScore="
            + fraudScore;

    LOG.info(resultLog);
    JobLogCapture.info(resultLog);

    // Giữ thời gian xử lý để có thể kiểm tra log khi Job đang chạy.
    try {
      Thread.sleep(10_000L);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();

      JobLogCapture.error("[FRAUD] Interrupted: orderId=" + orderId, e);

      return JobResult.fail("Interrupted during sleep");
    }

    JobLogCapture.info("[FRAUD] Completed: orderId=" + orderId);

    return JobResult.complete(
        Map.of(
            "fraudPassed", fraudPassed,
            "fraudScore", fraudScore));
  }
}
