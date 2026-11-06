package com.workflowplatform.sdk.worker.context;

import com.workflowplatform.sdk.api.model.JobKey;
import com.workflowplatform.sdk.worker.config.JobContextConfig;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public final class InMemoryJobLogBuffer implements JobLogBuffer {

  private final JobContextConfig config;
  private final ConcurrentHashMap<JobKey, JobEntry> entries = new ConcurrentHashMap<>();
  private final ScheduledExecutorService cleaner;

  public InMemoryJobLogBuffer(JobContextConfig config) {
    this.config = config;
    this.cleaner =
        Executors.newSingleThreadScheduledExecutor(
            r -> {
              Thread t = new Thread(r, "sdk-joblog-cleaner");
              t.setDaemon(true);
              return t;
            });
    this.cleaner.scheduleAtFixedRate(this::evictExpired, 1, 1, TimeUnit.MINUTES);
  }

  @Override
  public void record(JobKey jobKey, JobLogEntry entry) {
    if (jobKey == null || entry == null) return;
    JobEntry je = entries.computeIfAbsent(jobKey, k -> new JobEntry());
    synchronized (je) {
      je.lines.addLast(entry);
      while (je.lines.size() > config.maxLinesPerJob()) {
        je.lines.removeFirst();
      }
    }
    je.lastAccessAt = Instant.now();
    if (entries.size() > config.maxJobsRetained()) {
      evictOldest();
    }
  }

  @Override
  public List<JobLogEntry> snapshot(JobKey jobKey, Instant from, Instant to, int maxLines) {
    if (jobKey == null) return List.of();
    JobEntry je = entries.get(jobKey);
    if (je == null) return List.of();
    je.lastAccessAt = Instant.now();

    List<JobLogEntry> all;
    synchronized (je) {
      all = new ArrayList<>(je.lines);
    }

    List<JobLogEntry> filtered = new ArrayList<>();
    for (JobLogEntry e : all) {
      if (from != null && e.occurredAt().isBefore(from)) continue;
      if (to != null && e.occurredAt().isAfter(to)) continue;
      filtered.add(e);
    }
    if (maxLines > 0 && filtered.size() > maxLines) {
      return new ArrayList<>(filtered.subList(filtered.size() - maxLines, filtered.size()));
    }
    return filtered;
  }

  @Override
  public List<JobLogEntry> recent(JobKey jobKey, int maxLines) {
    return snapshot(jobKey, null, null, maxLines);
  }

  @Override
  public void evict(JobKey jobKey) {
    if (jobKey != null) entries.remove(jobKey);
  }

  @Override
  public void evictAll() {
    entries.clear();
  }

  @Override
  public int size() {
    return entries.size();
  }

  private void evictExpired() {
    Instant cutoff = Instant.now().minus(config.retentionTtl());
    entries.entrySet().removeIf(e -> e.getValue().lastAccessAt.isBefore(cutoff));
  }

  private void evictOldest() {
    JobKey oldestKey = null;
    Instant oldest = null;
    for (Map.Entry<JobKey, JobEntry> e : entries.entrySet()) {
      Instant t = e.getValue().lastAccessAt;
      if (oldest == null || t.isBefore(oldest)) {
        oldest = t;
        oldestKey = e.getKey();
      }
    }
    if (oldestKey != null) entries.remove(oldestKey);
  }

  private static final class JobEntry {
    final ArrayDeque<JobLogEntry> lines = new ArrayDeque<>();
    volatile Instant lastAccessAt = Instant.now();
  }
}
