package com.workflowplatform.core.platform.workflowengine.zeebe.export.integration;

import com.workflowplatform.core.platform.workflowengine.zeebe.export.entity.ZeebeExportedRecord;
import java.util.List;

public interface QueuePort {
  void enqueue(List<ZeebeExportedRecord> records);

  ZeebeExportedRecord dequeue();

  /** Số bytes hiện tại trong queue. */
  long currentBytes();

  /** Capacity hiện tại (bytes). */
  long capacityBytes();

  /** Ngưỡng cảnh báo (bytes) — % của capacity. */
  long watermarkBytes();

  /** Tổng bytes đã nhận từ trước đến giờ. */
  long enqueuedBytesTotal();

  /** Tổng bytes đã xử lý. */
  long dequeuedBytesTotal();

  /** Tổng bytes bị drop (do queue đầy). */
  long droppedBytesTotal();

  /** Tổng số record bị drop — để biết tổn thất thực tế. */
  long droppedRecordsTotal();
}
