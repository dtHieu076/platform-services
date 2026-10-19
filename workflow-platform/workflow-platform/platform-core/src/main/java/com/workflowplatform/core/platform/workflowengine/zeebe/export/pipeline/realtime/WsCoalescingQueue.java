package com.workflowplatform.core.platform.workflowengine.zeebe.export.pipeline.realtime;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * In-memory queue coalesce các WS update theo key (env + instance + type).
 *
 * <p>Khi offer 2 update cùng key, update sau đè update trước — client chỉ cần biết trạng thái mới
 * nhất. Đây là lý do WS có thể dùng in-memory không cần durable: client reconnect sẽ query lại từ
 * DB và lấy state đúng.
 *
 * <p><b>Bound:</b> nếu số key vượt maxCapacity, offer bị reject (metric đếm drop). Đây là "best
 * effort" — drop WS không ảnh hưởng correctness.
 */
@Component
public class WsCoalescingQueue {

  private static final Logger LOG = LoggerFactory.getLogger(WsCoalescingQueue.class);

  private final ConcurrentMap<String, WsUpdate> pending = new ConcurrentHashMap<>();
  private final AtomicLong totalOffered = new AtomicLong();
  private final AtomicLong totalCoalesced = new AtomicLong();
  private final AtomicLong totalDropped = new AtomicLong();
  private final int maxCapacity;

  public WsCoalescingQueue(
      @Value("${platform.zeebe-export.ws-queue.max-capacity:50000}") int maxCapacity) {
    this.maxCapacity = maxCapacity;
    LOG.info("ws_coalescing_queue_initialized maxCapacity={}", maxCapacity);
  }

  public void offer(WsUpdate update) {
    if (update == null) return;
    totalOffered.incrementAndGet();
    String key = update.coalesceKey();

    WsUpdate existing = pending.get(key);
    if (existing == null) {
      if (pending.size() >= maxCapacity) {
        totalDropped.incrementAndGet();
        if (totalDropped.get() % 1000 == 1) {
          LOG.warn("ws_queue_full size={} dropped_total={}", pending.size(), totalDropped.get());
        }
        return;
      }
      pending.put(key, update);
    } else {
      pending.put(key, update);
      totalCoalesced.incrementAndGet();
    }
  }

  /** Drain tối đa {@code limit} entry. Entry bị remove khỏi queue khi trả về. */
  public List<WsUpdate> drain(int limit) {
    if (pending.isEmpty()) return List.of();
    List<WsUpdate> out = new ArrayList<>(Math.min(limit, pending.size()));
    for (var iterator = pending.entrySet().iterator(); iterator.hasNext() && out.size() < limit; ) {
      out.add(iterator.next().getValue());
      iterator.remove();
    }
    return out;
  }

  public int size() {
    return pending.size();
  }

  public long totalOffered() {
    return totalOffered.get();
  }

  public long totalCoalesced() {
    return totalCoalesced.get();
  }

  public long totalDropped() {
    return totalDropped.get();
  }
}
