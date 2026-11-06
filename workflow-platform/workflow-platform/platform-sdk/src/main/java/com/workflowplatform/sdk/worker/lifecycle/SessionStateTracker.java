package com.workflowplatform.sdk.worker.lifecycle;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

public final class SessionStateTracker {

  private final AtomicReference<Instant> lastConnectedAt = new AtomicReference<>();
  private final AtomicReference<Instant> lastDisconnectedAt = new AtomicReference<>();
  private final AtomicReference<Instant> lastHeartbeatSentAt = new AtomicReference<>();
  private final AtomicReference<Instant> lastInboundAt = new AtomicReference<>();
  private final AtomicReference<Long> ackLatencyMs = new AtomicReference<>();
  private final AtomicInteger consecutiveHeartbeatMisses = new AtomicInteger(0);
  private final AtomicReference<String> state = new AtomicReference<>("DISCONNECTED");

  public void onConnected() {
    lastConnectedAt.set(Instant.now());
    state.set("CONNECTED");
    consecutiveHeartbeatMisses.set(0);
  }

  public void onDisconnected(String reason) {
    lastDisconnectedAt.set(Instant.now());
    state.set("DISCONNECTED");
    consecutiveHeartbeatMisses.incrementAndGet();
  }

  public void onHeartbeatSent(Instant at) {
    lastHeartbeatSentAt.set(at != null ? at : Instant.now());
  }

  public void onInboundMessage(Instant at) {
    Instant now = at != null ? at : Instant.now();
    Instant sent = lastHeartbeatSentAt.get();
    if (sent != null) {
      long latency = Duration.between(sent, now).toMillis();
      if (latency >= 0) ackLatencyMs.set(latency);
    }
    lastInboundAt.set(now);
  }

  public void onHeartbeatMiss() {
    consecutiveHeartbeatMisses.incrementAndGet();
  }

  public Snapshot snapshot() {
    return new Snapshot(
        lastConnectedAt.get(),
        lastDisconnectedAt.get(),
        lastHeartbeatSentAt.get(),
        ackLatencyMs.get(),
        consecutiveHeartbeatMisses.get(),
        state.get());
  }

  public record Snapshot(
      Instant lastConnectedAt,
      Instant lastDisconnectedAt,
      Instant lastHeartbeatSentAt,
      Long ackLatencyMs,
      int consecutiveHeartbeatMisses,
      String connectionState) {}
}
