package com.workflowplatform.core.notification.integration.adapter;

import com.workflowplatform.core.notification.integration.NotificationTimePort;
import com.workflowplatform.core.shared.port.ClockPort;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SystemNotificationTimeAdapter implements NotificationTimePort {

  private final ClockPort clock;

  @Override
  public Instant now() {
    return clock.now();
  }
}
