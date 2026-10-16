package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.wal;

import java.time.Instant;
import java.util.List;

/**
 * Giao diện cho Write-Ahead Log.
 *
 * <p>Ba thao tác cốt lõi:
 *
 * <ul>
 *   <li>{@link #append(List)} — ghi một batch record, trả về sequence range.
 *   <li>{@link #awaitDurable(long)} — chờ tới khi sequence chỉ định đã fsync.
 *   <li>{@link #read(long)} — đọc một entry theo sequence.
 * </ul>
 *
 * <p><b>Bất biến:</b> sequence tăng đơn điệu, bắt đầu từ 1. Không bao giờ tái sử dụng. Đây là khóa
 * checkpoint cho recovery.
 */
public interface WriteAheadLog {

  /**
   * Append một batch entry. Trả về kết quả chứa sequence range đã được cấp.
   *
   * <p>Phương thức này KHÔNG đảm bảo durability. Caller phải gọi {@link #awaitDurable(long)} với
   * sequence cuối cùng để chờ fsync.
   */
  WalAppendResult append(List<WalEntry> entries);

  /**
   * Chờ tới khi toàn bộ entry có sequence ≤ {@code sequence} đã được fsync. Trả về ngay nếu đã
   * durable.
   */
  void awaitDurable(long sequence);

  /** Đọc entry theo sequence. Ném {@link IllegalArgumentException} nếu sequence chưa tồn tại. */
  WalEntry read(long sequence);

  /** Đọc liên tiếp từ {@code fromSequence} tối đa {@code maxCount} entry. */
  List<WalEntry> readRange(long fromSequence, int maxCount);

  /** Sequence lớn nhất đã được append. */
  long lastAppendedSequence();

  /** Sequence lớn nhất đã được fsync. */
  long lastDurableSequence();

  /** Thời điểm hoạt động cuối. */
  Instant lastActivityAt();

  /** Đóng WAL, flush toàn bộ buffer. */
  void close();
}
