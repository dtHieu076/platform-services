package com.workflowplatform.core.platform.time;

import com.workflowplatform.core.shared.application.port.out.ClockPort;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public final class SystemClockAdapter implements ClockPort {

  private final Clock clock;

  @Override
  public Instant now() {
    return clock.instant();
  }
}
