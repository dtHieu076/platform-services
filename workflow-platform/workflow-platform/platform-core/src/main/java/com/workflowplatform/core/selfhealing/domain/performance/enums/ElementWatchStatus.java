package com.workflowplatform.core.selfhealing.domain.performance.enums;

/**
 * Trạng thái theo dõi của một element trong watchlist.
 *
 * <p>OK       — đủ baseline, không có anomaly đang mở, bucket gần đây.
 * <p>ANOMALY  — có insight đang mở (NEW/ACKNOWLEDGED).
 * <p>LEARNING — chưa đủ bucket để tự tin phát hiện (mặc định &lt;20 hoặc &lt;72h).
 * <p>STALE    — có dữ liệu nhưng bucket cuối đã quá cũ (&gt;6h), element đã ngừng chạy.
 */
public enum ElementWatchStatus {
  OK,
  ANOMALY,
  LEARNING,
  STALE
}