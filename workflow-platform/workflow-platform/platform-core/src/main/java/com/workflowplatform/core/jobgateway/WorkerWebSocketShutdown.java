package com.workflowplatform.core.jobgateway;

import com.workflowplatform.core.jobgateway.dto.WsMessages;
import com.workflowplatform.core.jobgateway.service.WorkerSessionService;
import com.workflowplatform.core.jobgateway.session.WorkerSession;
import com.workflowplatform.core.jobgateway.session.WorkerSessionRegistry;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkerWebSocketShutdown {

  private final WorkerSessionRegistry registry;
  private final WorkerSessionService sessionService;

  @Value("${platform.worker-ws.shutdown-grace-period-ms:25000}")
  private long gracePeriodMs;

  @PreDestroy
  public void shutdown() {
    var sessions = registry.all();
    log.info(
        "ws_broadcast_shutdown sessionCount={} gracePeriodMs={}", sessions.size(), gracePeriodMs);

    for (WorkerSession s : sessions) {
      s.send(WsMessages.Shutdown.of("graceful", gracePeriodMs));
    }

    try {
      Thread.sleep(gracePeriodMs);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }

    sessionService.closeAll("server-shutdown");
    log.info("ws_shutdown_completed");
  }
}
