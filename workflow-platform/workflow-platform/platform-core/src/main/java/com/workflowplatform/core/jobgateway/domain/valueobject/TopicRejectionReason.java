package com.workflowplatform.core.jobgateway.domain.valueobject;

/*
 * Lý do một topic bị từ chối cấp phép khi Woker đăng ký.
 */
public enum TopicRejectionReason {
  /** Service không có `service_topic_permission` active với Topic này. */
  NO_PERMISSION,
  /** Topic không tồn tại trong environment yêu cầu. */
  TOPIC_NOT_FOUND,
  /** Topic tồn tại nhưng không ở trạng thái `active`. */
  TOPIC_INACTIVE
}
