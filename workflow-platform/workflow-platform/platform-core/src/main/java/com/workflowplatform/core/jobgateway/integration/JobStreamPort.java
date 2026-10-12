package com.workflowplatform.core.jobgateway.integration;

import com.workflowplatform.core.jobgateway.domain.model.ActivatedJob;
import com.workflowplatform.core.jobgateway.domain.valueobject.JobTimeout;
import com.workflowplatform.core.jobgateway.domain.valueobject.MaxJobs;
import com.workflowplatform.core.jobgateway.domain.valueobject.TopicName;
import java.time.Duration;
import java.util.Objects;

/**
 * Outbound port cho server-side streaming RPC của workflow engine.
 *
 * <p>Thay cho mô hình ActivateJobs long-poll cũ. Broker push job qua {@code onJob} callback; stream
 * được giữ mở cho đến khi caller {@link StreamSubscription#close()}.
 *
 * <p>Đây là push-based port — không có khái niệm "long-poll timeout". {@code lockTimeout} là
 * duration job giữ lock sau khi được push; {@code openTimeout} chỉ giới hạn thời gian mở stream.
 */
public interface JobStreamPort {

  StreamSubscription openStream(StreamRequest request, StreamListener listener);

  /**
   * @param topic topic cần mở stream
   * @param bufferSize số job tối đa broker có thể push vào buffer của stream này (server-side
   *     buffer). Nên set ≈ tổng capacity các session + slack nhỏ.
   * @param lockTimeout thời gian giữ lock cho mỗi job push về. Phải >= thời gian xử lý + buffer
   *     reconnect.
   * @param openTimeout timeout cho thao tác mở stream.
   */
  record StreamRequest(
      TopicName topic, MaxJobs bufferSize, JobTimeout lockTimeout, Duration openTimeout) {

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
