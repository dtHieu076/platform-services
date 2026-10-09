package com.workflowplatform.core.topic.domain.policy;

import com.workflowplatform.core.topic.domain.valueobject.MaxRetryCount;
import com.workflowplatform.core.topic.domain.valueobject.RetryBackoffMillis;
import com.workflowplatform.core.topic.domain.valueobject.RetryTimeoutMillis;
import org.springframework.stereotype.Component;

@Component
public final class TopicConfigPolicy {
  public void validate(
      MaxRetryCount maxRetryCount,
      RetryBackoffMillis retryBackoffMillis,
      RetryTimeoutMillis retryTimeoutMillis) {
    if (maxRetryCount.value() == 0 && retryBackoffMillis.value() > 0) {
      throw new IllegalArgumentException("TOPIC_BACKOFF_REQUIRES_RETRIES");
    }
    if (retryBackoffMillis.value() > retryTimeoutMillis.value()) {
      throw new IllegalArgumentException("TOPIC_BACKOFF_MUST_NOT_EXCEED_TIMEOUT");
    }
  }
}
