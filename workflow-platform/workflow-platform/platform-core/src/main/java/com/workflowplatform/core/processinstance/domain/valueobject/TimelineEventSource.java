package com.workflowplatform.core.processinstance.domain.valueobject;

/** Nguồn phát sinh sự kiện timeline. */
public enum TimelineEventSource {

  /** Handler phía Core, gọi bởi request từ SDK (start/suspend/terminate/...). */
  CORE,

  /** Zeebe exporter đẩy record về. */
  ZEEBE_EXPORT,

  /** Ghi từ SDK (tương lai, nếu SDK đẩy event trực tiếp). */
  SDK
}
