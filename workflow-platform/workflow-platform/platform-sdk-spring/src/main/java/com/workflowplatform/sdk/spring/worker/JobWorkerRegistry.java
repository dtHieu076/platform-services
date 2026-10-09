package com.workflowplatform.sdk.spring.worker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Bộ nhớ tạm thời trong suốt quá trình bootstrap. Lưu list JobWorkerMethodMetadata (đã tìm thấy) và
 * set topic đã dùng.
 */
public final class JobWorkerRegistry {

  private static final Logger LOG = LoggerFactory.getLogger(JobWorkerRegistry.class);

  private final List<JobWorkerMethodMetadata> methods = new ArrayList<>();
  private final Set<String> claimedTopics = new HashSet<>();

  public void register(JobWorkerMethodMetadata metadata) {
    String topic = metadata.getAnnotation().topic();
    if (!claimedTopics.add(topic)) {
      String previous = findPreviousHandlerForTopic(topic);
      throw new IllegalStateException(
          "Duplicate @JobWorker(topic=\""
              + topic
              + "\"): "
              + metadata.qualifiedName()
              + " conflicts with "
              + previous
              + ". Each topic must have exactly one handler.");
    }
    methods.add(metadata);
    LOG.info("Registered @JobWorker method {} on topic '{}'", metadata.qualifiedName(), topic);
  }

  /** Snapshot of every registered method, in registration order. */
  public List<JobWorkerMethodMetadata> getAll() {
    return Collections.unmodifiableList(new ArrayList<>(methods));
  }

  public int size() {
    return methods.size();
  }

  // -----------------------------------------------------------------
  // Internals
  // -----------------------------------------------------------------

  private String findPreviousHandlerForTopic(String topic) {
    for (JobWorkerMethodMetadata m : methods) {
      if (topic.equals(m.getAnnotation().topic())) {
        return m.qualifiedName();
      }
    }
    return "<unknown>";
  }
}
