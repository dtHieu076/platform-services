package com.workflowplatform.core.selfhealing.core.llm;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Slf4j
@Primary
@Component
public class LlmGateway implements AgentModelPort {
  private static final UUID NIL = new UUID(0, 0);
  private static final long DEFAULT_QUOTA_COOLDOWN_MS = Duration.ofHours(1).toMillis();
  private final SpringAiModelAdapter delegate;
  private final Map<UUID, Limiter> limiters = new ConcurrentHashMap<>();

  @Value("${platform.selfhealing.agent.provider-tpm:8000}")
  private int tpm;

  @Value("${platform.selfhealing.agent.provider-max-concurrency:2}")
  private int maxConcurrency;

  @Value("${platform.selfhealing.agent.completion-reserve:600}")
  private int completionReserve;

  // F7: giảm 3000→1500. Worker pool chỉ 8 thread; 8 session cùng 429 block 3s
  // là đứng toàn bộ pool. 1500ms đủ cho jitter ngắn.
  @Value("${platform.selfhealing.agent.max-inline-wait-ms:1500}")
  private long maxInlineWaitMs;

  // F7: cap retryAfter — tránh provider trả Retry-After khổng lồ (vài phút)
  // làm session bị đẩy lịch quá xa, trễ SLA.
  @Value("${platform.selfhealing.agent.gateway-hard-cap-ms:60000}")
  private long hardCapMs;

  public LlmGateway(SpringAiModelAdapter delegate) {
    this.delegate = delegate;
  }

  @Override
  public ProviderAvailability availability(UUID providerConfigId) {
    UUID key = providerConfigId == null ? NIL : providerConfigId;
    Limiter limiter = limiters.get(key);
    if (limiter == null) {
      return new ProviderAvailability(true, false, null);
    }
    long now = System.currentTimeMillis();
    long retryAt = limiter.quotaExhaustedUntil;
    if (retryAt <= now) {
      limiter.clearQuotaExhaustion();
      return new ProviderAvailability(true, false, null);
    }
    return new ProviderAvailability(false, true, Instant.ofEpochMilli(retryAt));
  }

  @Override
  public ModelTurn chat(ModelRequest req) throws ModelException {
    UUID key = req.providerConfigId() == null ? NIL : req.providerConfigId();
    Limiter lim = limiters.computeIfAbsent(key, k -> new Limiter(tpm, maxConcurrency));
    long reserve =
        Math.max(
            completionReserve, estimate(req) - (long) (lim.lastCached * 0.8) + completionReserve);
    try {
      if (!lim.permits.tryAcquire(maxInlineWaitMs, TimeUnit.MILLISECONDS))
        throw new ModelException(
            ModelException.Kind.RATE_LIMIT, "gateway: concurrency", null, 2_000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ModelException(ModelException.Kind.RATE_LIMIT, "gateway: interrupted", e, 2_000);
    }
    long[] entry = null;
    try {
      long waited = 0;
      while (entry == null) {
        Limiter.Try t = lim.tryReserve(reserve, System.currentTimeMillis());
        if (t.entry != null) {
          entry = t.entry;
        } else {
          if (t.waitMs > maxInlineWaitMs - waited) {
            long retryAfter = Math.min(t.waitMs, hardCapMs);
            throw new ModelException(
                ModelException.Kind.RATE_LIMIT, "gateway: tpm budget", null, retryAfter);
          }
          Thread.sleep(t.waitMs);
          waited += t.waitMs;
        }
      }
      ModelTurn turn = delegate.chat(req);
      lim.settle(
          entry, Math.max(0, turn.promptTokens() - turn.cachedTokens()) + turn.completionTokens());
      lim.lastCached = turn.cachedTokens();
      return turn;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ModelException(ModelException.Kind.RATE_LIMIT, "gateway: interrupted", e, 2_000);
    } catch (ModelException ex) {
      if (entry != null) {
        lim.settle(entry, 0);
      }
      if (ex.kind() == ModelException.Kind.QUOTA_EXHAUSTED) {
        long cooldown = ex.retryAfterMs() > 0 ? ex.retryAfterMs() : DEFAULT_QUOTA_COOLDOWN_MS;
        lim.markQuotaExhausted(cooldown);
        log.warn(
            "provider_quota_exhausted key={} retryAt={}",
            key,
            Instant.ofEpochMilli(lim.quotaExhaustedUntil));
      } else if (ex.kind() == ModelException.Kind.RATE_LIMIT) {
        lim.blockFor(Math.max(ex.retryAfterMs(), 1_000));
        log.warn("provider_rate_limited key={} retryAfterMs={}", key, ex.retryAfterMs());
      }
      throw ex;
    } finally {
      lim.permits.release();
    }
  }

  @Override
  public ProbeResult probe(ProbeRequest req) {
    return delegate.probe(req);
  }

  private static long estimate(ModelRequest req) {
    long chars = 0;
    for (var m : req.messages()) {
      chars += m.content() == null ? 0 : m.content().length();
      for (var c : m.toolCalls())
        chars += CanonicalJson.write(c.args()).length() + c.name().length();
    }
    for (var s : req.toolSpecs())
      chars += s.description().length() + CanonicalJson.write(s.inputSchema()).length();
    return (chars + 2) / 3; // bảo thủ: tiếng Việt tốn token hơn ước lượng char/4
  }

  private static final class Limiter {
    final int tpm;
    final Semaphore permits;
    final Deque<long[]> window = new ArrayDeque<>();
    volatile long blockedUntil;
    volatile long quotaExhaustedUntil;
    volatile int lastCached;

    Limiter(int tpm, int concurrency) {
      this.tpm = tpm;
      this.permits = new Semaphore(Math.max(1, concurrency));
    }

    record Try(long[] entry, long waitMs) {}

    synchronized void markQuotaExhausted(long cooldownMs) {
      long until = System.currentTimeMillis() + Math.max(cooldownMs, DEFAULT_QUOTA_COOLDOWN_MS);
      quotaExhaustedUntil = Math.max(quotaExhaustedUntil, until);
    }

    synchronized void clearQuotaExhaustion() {
      quotaExhaustedUntil = 0;
    }

    synchronized Try tryReserve(long tokens, long now) {
      window.removeIf(e -> now - e[0] >= 60_000);
      if (now < blockedUntil) return new Try(null, blockedUntil - now);
      long used = window.stream().mapToLong(e -> e[1]).sum();
      long cap = (long) (tpm * 0.9);
      if (window.isEmpty() || used + tokens <= cap) {
        long[] e = {now, tokens};
        window.addLast(e);
        return new Try(e, 0);
      }
      long need = used + tokens - cap, freed = 0;
      for (long[] e : window) {
        freed += e[1];
        if (freed >= need) return new Try(null, Math.max(200, e[0] + 60_000 - now));
      }
      return new Try(null, 60_000);
    }

    synchronized void settle(long[] entry, long actual) {
      entry[1] = actual;
    }

    void blockFor(long ms) {
      blockedUntil = Math.max(blockedUntil, System.currentTimeMillis() + ms);
    }
  }
}
