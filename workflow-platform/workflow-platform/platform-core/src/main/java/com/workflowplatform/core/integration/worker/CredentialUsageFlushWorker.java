package com.workflowplatform.core.integration.worker;

import com.workflowplatform.core.integration.integration.adapter.CredentialUsageTracker;
import com.workflowplatform.core.integration.repository.CredentialUsageStatsRepository;
import com.workflowplatform.core.integration.repository.ServiceCredentialRepository;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CredentialUsageFlushWorker {

  private final CredentialUsageTracker tracker;
  private final CredentialUsageStatsRepository stats;
  private final ServiceCredentialRepository credentials;
  private final ClockPort clock;

  @Scheduled(fixedDelayString = "${platform.integration.credential-usage.flush-delay-ms:30000}")
  @Transactional
  public void flush() {
    Map<UUID, CredentialUsageTracker.Snapshot> buffer = tracker.drain();
    if (buffer.isEmpty()) return;

    Instant now = clock.now();
    LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
    int flushed = 0;

    for (Map.Entry<UUID, CredentialUsageTracker.Snapshot> entry : buffer.entrySet()) {
      UUID credentialId = entry.getKey();
      CredentialUsageTracker.Snapshot snapshot = entry.getValue();

      try {
        stats.upsertIncrement(UUID.randomUUID(), credentialId, today, snapshot.count(), now);

        credentials
            .findById(credentialId)
            .ifPresent(
                cred -> {
                  cred.markUsed(snapshot.lastAt(), snapshot.lastIp());
                  credentials.save(cred);
                });

        flushed++;
      } catch (RuntimeException ex) {
        log.warn(
            "credential_usage_flush_failed credentialId={} error={}",
            credentialId,
            ex.getMessage());
      }
    }

    log.debug("credential_usage_flushed credentials={} drained={}", flushed, buffer.size());
  }
}
