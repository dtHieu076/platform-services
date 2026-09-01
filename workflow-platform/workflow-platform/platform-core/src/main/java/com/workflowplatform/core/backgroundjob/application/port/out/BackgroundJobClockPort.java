package com.workflowplatform.core.backgroundjob.application.port.out;

import java.time.Instant;

public interface BackgroundJobClockPort {
    Instant now();
}
