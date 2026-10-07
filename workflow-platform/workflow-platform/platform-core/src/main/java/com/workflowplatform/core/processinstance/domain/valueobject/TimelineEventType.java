package com.workflowplatform.core.processinstance.domain.valueobject;

/**
 * Loại sự kiện được ghi vào timeline. Mỗi giá trị tương ứng một cột `event_type` trong bảng
 * `process_instance_timeline_events`.
 */
public enum TimelineEventType {

  // CORE-side (SDK-facing handler)
  INSTANCE_STARTED,
  INSTANCE_SUSPENDED,
  INSTANCE_RESUMED,
  INSTANCE_TERMINATED,
  TOKEN_MOVED,
  VARIABLE_OVERRIDDEN,

  // ZEEBE_EXPORT — PROCESS_INSTANCE
  INSTANCE_COMPLETED,
  ELEMENT_ACTIVATED,
  ELEMENT_COMPLETED,
  ELEMENT_TERMINATED,
  VARIABLE_UPDATED,

  // ZEEBE_EXPORT — JOB
  JOB_ACTIVATED,
  JOB_COMPLETED,
  JOB_FAILED,
  JOB_CANCELED,

  // ZEEBE_EXPORT — INCIDENT
  INCIDENT_OPENED,
  INCIDENT_RESOLVED,

  // ZEEBE_EXPORT — USER_TASK
  USER_TASK_CREATED,
  USER_TASK_CLAIMED,
  USER_TASK_COMPLETED,
  USER_TASK_CANCELED
}
