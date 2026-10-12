package com.workflowplatform.core.jobgateway.session;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class WorkerSessionWatchdog {

  // Cần cải tiến để phát hiện worker chủ động off hay do bị sập

  //   private final WorkerSessionRegistry registry;
  //   private final WorkerSessionService sessionService;

  //   @Value("${platform.worker-ws.session-idle-timeout-ms:90000}")
  //   private long idleTimeoutMs;

  //   @Scheduled(fixedDelayString = "${platform.worker-ws.watchdog-interval-ms:30000}")
  //   public void scan() {
  //     long now = System.currentTimeMillis();
  //     for (WorkerSession s : registry.all()) {
  //       long last = s.getLastHeartbeatAt().get();
  //       long idle = now - last;
  //       if (last > 0 && idle > idleTimeoutMs) {
  //         log.warn("worker_session_idle_timeout workerId={} idleMs={}", s.getWorkerId(), idle);
  //         s.close("idle-timeout");
  //         sessionService.onSessionClosed(s.getSessionId());
  //       }
  //     }
  //   }
}
