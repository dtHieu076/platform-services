package com.workflowplatform.core.jobgateway.integration;

import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.time.Duration;
import java.util.Objects;

public interface JobStreamPort {

  StreamSubscription openStream(StreamRequest request, StreamListener listener);

  record StreamRequest(
      TopicName topic, // nghe topic nào?
      MaxJobs bufferSize, // Zeebe được đẩy tối đa bao nhiêu job?
      JobTimeout lockTimeout, // giữ lock mỗi job trong bao lâu?
      Duration openTimeout // chờ mở stream tối đa bao lâu?
      ) {

    public StreamRequest {
      Objects.requireNonNull(topic, "topic");
      Objects.requireNonNull(bufferSize, "bufferSize");
      Objects.requireNonNull(lockTimeout, "lockTimeout");
      Objects.requireNonNull(openTimeout, "openTimeout");
      if (openTimeout.isZero() || openTimeout.isNegative()) {
        throw new IllegalArgumentException("openTimeout must be positive");
      }
    }
  }

  /** Callback nhận sự kiện từ stream. Mọi exception trong {@code onJob} phải được nuốt. */
  interface StreamListener {

    void onJob(ActivatedJob job);

    /**
     * Gọi khi stream đóng (chủ động hoặc do lỗi). Caller chịu trách nhiệm quyết định có mở lại
     * stream hay không.
     */
    void onStreamClosed(Throwable cause);
  }

  /** Handle để đóng stream. */
  interface StreamSubscription extends AutoCloseable {

    TopicName topic();

    boolean isActive();

    @Override
    void close();
  }
}
