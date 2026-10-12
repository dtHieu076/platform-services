package com.workflowplatform.core.processinstance.entity.enums;

public enum TimelineEventType {
  // Core-side (SDK-facing handler)
  INSTANCE_STARTED,
  INSTANCE_SUSPENDED,
  INSTANCE_RESUMED,
  INSTANCE_TERMINATED,
  TOKEN_MOVED,
  VARIABLE_OVERRIDDEN,

  // Zeebe export — process instance
  INSTANCE_COMPLETED,
  ELEMENT_ACTIVATED,
  ELEMENT_COMPLETED,
  ELEMENT_TERMINATED,
  VARIABLE_UPDATED,

  // Zeebe export — job
  JOB_ACTIVATED,
  JOB_COMPLETED,
  JOB_FAILED,
  JOB_CANCELED,

  // Zeebe export — incident
  INCIDENT_OPENED,
  INCIDENT_RESOLVED,

  // Zeebe export — user task
  USER_TASK_CREATED,
  USER_TASK_CLAIMED,
  USER_TASK_COMPLETED,
  USER_TASK_CANCELED
}
