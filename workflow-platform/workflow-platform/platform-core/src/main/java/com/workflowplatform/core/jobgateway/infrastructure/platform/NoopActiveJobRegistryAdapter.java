package com.workflowplatform.core.jobgateway.infrastructure.platform;

import com.workflowplatform.core.jobgateway.application.port.out.ActiveJobRegistryPort;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * No-op implementation of {@link ActiveJobRegistryPort}.
 *
 * <p>This adapter does not communicate with Zeebe and does not extend any job deadline. The return
 * value preserves the existing contract behavior only. It must not be interpreted as a Zeebe
 * acknowledgement.
 */
public final class NoopActiveJobRegistryAdapter implements ActiveJobRegistryPort {

  private static final Logger LOG = LoggerFactory.getLogger(NoopActiveJobRegistryAdapter.class);

  @Override
  public int extendDeadlines(String workerId, List<Long> activeJobKeys) {

    List<Long> requestedJobKeys = sortedJobKeys(activeJobKeys);

    int existingReportedCount = requestedJobKeys.size();

    if (requestedJobKeys.isEmpty()) {
      LOG.debug(
          "deadline_extension_noop workerId={}"
              + " requestedJobCount=0"
              + " requestedJobKeys=[]"
              + " zeebeCommandSent=false"
              + " existingReportedCount=0");

      return 0;
    }

    /*
     * Không thay đổi behavior trong lượt observability này.
     *
     * Adapter cũ trả số lượng activeJobKeys dù không gửi command nào
     * tới Zeebe. Giữ nguyên giá trị trả về để tránh thay đổi contract,
     * nhưng log bắt buộc nói rõ không có deadline nào được gia hạn.
     */
    LOG.warn(
        "deadline_extension_not_performed workerId={}"
            + " adapter=noop requestedJobCount={}"
            + " requestedJobKeys={}"
            + " zeebeCommandSent=false"
            + " actualZeebeExtendedCount=unknown"
            + " existingReportedCount={}",
        workerId,
        requestedJobKeys.size(),
        requestedJobKeys,
        existingReportedCount);

    return existingReportedCount;
  }

  private static List<Long> sortedJobKeys(List<Long> jobKeys) {

    if (jobKeys == null || jobKeys.isEmpty()) {
      return List.of();
    }

    List<Long> sorted = new ArrayList<>(jobKeys);
    sorted.removeIf(Objects::isNull);
    Collections.sort(sorted);

    return List.copyOf(sorted);
  }
}
